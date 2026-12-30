/*
 * ABCRL Pressure Monitor Node — Bare-Metal ATmega328P (Arduino Uno / Nano)
 * Direct register programming only (no analogRead(), delay(), or Serial).
 *
 * Wiring:
 *   - Potentiometer (0-450 kPa sim): VCC -> 5V, GND -> GND, SIG -> A0 (ADC0)
 *   - Alarm LED + 220R Resistor:     D13 (PB5) -> 220R -> LED(+) -> GND
 *   - Alarm Piezo Buzzer:            D8  (PB0) -> Buzzer(+) -> GND
 *   - UART TX (9600 baud, 8N1):      D1  (TXD / PD1)
 *
 * 8-Byte Binary Packet Layout (MSB first for 16-bit pressure):
 *   Byte 0: 0xAA        Start byte
 *   Byte 1: 0x01        Device ID
 *   Byte 2: uint8_t     Pressure High Byte (pressure_kpa >> 8)
 *   Byte 3: uint8_t     Pressure Low Byte  (pressure_kpa & 0xFF)
 *   Byte 4: uint8_t     Status Flags (bit0=LOW<180/clr>190, bit1=DROP>20kPa, bit2=30s_HEARTBEAT)
 *   Byte 5: uint8_t     Sequence Counter (0..255 wrapping)
 *   Byte 6: uint8_t     Pressure drop since last sample (kPa, clamped 0..255)
 *   Byte 7: uint8_t     CRC-8 (SMBus poly 0x07, init 0x00 over bytes 0..6)
 */

#include <avr/io.h>
#include <avr/interrupt.h>
#include <avr/sleep.h>
#include <avr/wdt.h>

#define PKT_START_BYTE   0xAA
#define DEVICE_ID        0x01
#define LOW_ALARM_KPA    180
#define CLEAR_ALARM_KPA  190
#define RAPID_DROP_KPA   20
#define REPORT_SEC       30

#define FLAG_LOW_PRESS   0x01
#define FLAG_RAPID_DROP  0x02
#define FLAG_HEARTBEAT   0x04

volatile uint8_t wdt_fired = 0;
uint8_t pkt[8];

ISR(WDT_vect) {
    wdt_fired = 1;
}

uint8_t crc8_compute(void) {
    uint8_t crc = 0x00;
    for (uint8_t i = 0; i < 7; i++) {
        crc ^= pkt[i];
        for (uint8_t b = 0; b < 8; b++) {
            if (crc & 0x80) {
                crc = ((crc << 1) ^ 0x07) & 0xFF;
            } else {
                crc = (crc << 1) & 0xFF;
            }
        }
    }
    return crc;
}

void uart_init_9600(void) {
    UBRR0H = 0;
    UBRR0L = 103; // 16 MHz / (16 * 9600) - 1 = 103
    UCSR0B = (1 << TXEN0);
    UCSR0C = (1 << UCSZ01) | (1 << UCSZ00); // 8N1
}

void uart_send_byte(uint8_t b) {
    while (!(UCSR0A & (1 << UDRE0)));
    UDR0 = b;
}

void uart_send_packet(uint16_t pressure_kpa, uint8_t flags, uint8_t seq, uint8_t drop_kpa) {
    PRR &= ~(1 << PRUSART0);
    pkt[0] = PKT_START_BYTE;
    pkt[1] = DEVICE_ID;
    pkt[2] = (pressure_kpa >> 8) & 0xFF;
    pkt[3] = pressure_kpa & 0xFF;
    pkt[4] = flags;
    pkt[5] = seq;
    pkt[6] = drop_kpa;
    pkt[7] = crc8_compute();

    UCSR0A |= (1 << TXC0);
    for (uint8_t i = 0; i < 8; i++) {
        uart_send_byte(pkt[i]);
    }
    while (!(UCSR0A & (1 << TXC0))); // Ensure stop bit leaves shift register before sleep
}

uint16_t adc_read_a0(void) {
    PRR &= ~(1 << PRADC);
    ADMUX = (1 << REFS0); // AVcc reference, ADC0 (A0)
    ADCSRA = (1 << ADEN) | (1 << ADPS2) | (1 << ADPS1) | (1 << ADPS0); // 125 kHz @ 16 MHz
    ADCSRA |= (1 << ADSC);
    while (ADCSRA & (1 << ADSC));
    uint16_t raw = ADC;
    ADCSRA &= ~(1 << ADEN); // Power down ADC before sleeping (~230 uA saved)
    PRR |= (1 << PRADC);
    return raw;
}

void wdt_init_1s(void) {
    cli();
    wdt_reset();
    MCUSR &= ~(1 << WDRF);
    WDTCSR |= (1 << WDCE) | (1 << WDE);
    WDTCSR = (1 << WDIE) | (1 << WDP2) | (1 << WDP1); // 1.0 s interrupt mode (no reset)
    sei();
}

void enter_power_down(void) {
    PRR |= (1 << PRUSART0);
    set_sleep_mode(SLEEP_MODE_PWR_DOWN);
    sleep_enable();
    sleep_bod_disable();
    sei();
    sleep_cpu();
    sleep_disable();
}

int main(void) {
    // PB5 (D13) = Alarm LED, PB0 (D8) = Alarm Buzzer
    DDRB |= (1 << PB5) | (1 << PB0);
    PORTB &= ~((1 << PB5) | (1 << PB0));

    // Power Reduction Register: disable unused SPI, TWI, Timers 0/1/2
    PRR |= (1 << PRTWI) | (1 << PRSPI) | (1 << PRTIM0) | (1 << PRTIM1) | (1 << PRTIM2);

    uart_init_9600();
    wdt_init_1s();

    uint16_t raw0 = adc_read_a0();
    uint16_t prev_p = (uint16_t)(((uint32_t)raw0 * 450UL) / 1023UL);
    uint8_t low_alarm = (prev_p < LOW_ALARM_KPA) ? 1 : 0;
    uint8_t sec_cnt = 0;
    uint8_t seq = 0;

    uart_send_packet(prev_p, low_alarm ? FLAG_LOW_PRESS : FLAG_HEARTBEAT, seq++, 0);

    while (1) {
        enter_power_down();
        if (!wdt_fired) continue;
        wdt_fired = 0;
        sec_cnt++;

        uint16_t raw = adc_read_a0();
        uint16_t cur_p = (uint16_t)(((uint32_t)raw * 450UL) / 1023UL);
        uint16_t drop = (prev_p > cur_p) ? (prev_p - cur_p) : 0;
        uint8_t rapid_drop = (drop > RAPID_DROP_KPA) ? 1 : 0;

        // Hysteresis: trigger <180 kPa, clear only >190 kPa
        if (cur_p < LOW_ALARM_KPA) {
            low_alarm = 1;
        } else if (cur_p > CLEAR_ALARM_KPA) {
            low_alarm = 0;
        }

        if (low_alarm || rapid_drop) {
            PORTB |= (1 << PB5) | (1 << PB0);
        } else {
            PORTB &= ~((1 << PB5) | (1 << PB0));
        }

        if (low_alarm || rapid_drop || sec_cnt >= REPORT_SEC) {
            uint8_t flags = 0;
            if (low_alarm) flags |= FLAG_LOW_PRESS;
            if (rapid_drop) flags |= FLAG_RAPID_DROP;
            if (sec_cnt >= REPORT_SEC) {
                flags |= FLAG_HEARTBEAT;
                sec_cnt = 0;
            }
            uint8_t drop_u8 = (drop > 255) ? 255 : (uint8_t)(drop & 0xFF);
            uart_send_packet(cur_p, flags, seq++, drop_u8);
        }

        prev_p = cur_p;
    }
}
