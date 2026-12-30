/*
 * ABCRL Pressure Monitor Node — Bare-Metal ATmega328P (Arduino Uno / Nano)
 * Direct register programming only (no analogRead(), delay(), Serial, Wire.h, or Adafruit).
 *
 * Wiring:
 *   - Potentiometer (0-450 kPa sim): VCC -> 5V, GND -> GND, SIG -> A0 (ADC0)
 *   - OLED SSD1306 (128x64 I2C):     VCC -> 5V, GND -> GND, SDA -> A4, SCL -> A5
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

uint8_t pick5(uint8_t col, uint8_t c0, uint8_t c1, uint8_t c2, uint8_t c3, uint8_t c4) {
    if (col == 0) return c0;
    if (col == 1) return c1;
    if (col == 2) return c2;
    if (col == 3) return c3;
    return c4;
}

uint8_t font5x7_col(uint8_t ch, uint8_t col) {
    switch (ch) {
        case '0': return pick5(col, 0x3E, 0x51, 0x49, 0x45, 0x3E);
        case '1': return pick5(col, 0x00, 0x42, 0x7F, 0x40, 0x00);
        case '2': return pick5(col, 0x42, 0x61, 0x51, 0x49, 0x46);
        case '3': return pick5(col, 0x21, 0x41, 0x45, 0x4B, 0x31);
        case '4': return pick5(col, 0x18, 0x14, 0x12, 0x7F, 0x10);
        case '5': return pick5(col, 0x27, 0x45, 0x45, 0x45, 0x39);
        case '6': return pick5(col, 0x3C, 0x4A, 0x49, 0x49, 0x30);
        case '7': return pick5(col, 0x01, 0x71, 0x09, 0x05, 0x03);
        case '8': return pick5(col, 0x36, 0x49, 0x49, 0x49, 0x36);
        case '9': return pick5(col, 0x06, 0x49, 0x49, 0x29, 0x1E);
        case 'A': return pick5(col, 0x7E, 0x11, 0x11, 0x11, 0x7E);
        case 'C': return pick5(col, 0x3E, 0x41, 0x41, 0x41, 0x22);
        case 'D': return pick5(col, 0x7F, 0x41, 0x41, 0x22, 0x1C);
        case 'E': return pick5(col, 0x7F, 0x49, 0x49, 0x49, 0x41);
        case 'H': return pick5(col, 0x7F, 0x08, 0x08, 0x08, 0x7F);
        case 'I': return pick5(col, 0x00, 0x41, 0x7F, 0x41, 0x00);
        case 'K': return pick5(col, 0x7F, 0x08, 0x14, 0x22, 0x41);
        case 'L': return pick5(col, 0x7F, 0x40, 0x40, 0x40, 0x40);
        case 'M': return pick5(col, 0x7F, 0x02, 0x0C, 0x02, 0x7F);
        case 'N': return pick5(col, 0x7F, 0x04, 0x08, 0x10, 0x7F);
        case 'O': return pick5(col, 0x3E, 0x41, 0x41, 0x41, 0x3E);
        case 'P': return pick5(col, 0x7F, 0x09, 0x09, 0x09, 0x06);
        case 'R': return pick5(col, 0x7F, 0x09, 0x19, 0x29, 0x46);
        case 'S': return pick5(col, 0x46, 0x49, 0x49, 0x49, 0x31);
        case 'T': return pick5(col, 0x01, 0x01, 0x7F, 0x01, 0x01);
        case 'U': return pick5(col, 0x3F, 0x40, 0x40, 0x40, 0x3F);
        case 'W': return pick5(col, 0x3F, 0x40, 0x38, 0x40, 0x3F);
        case ':': return pick5(col, 0x00, 0x36, 0x36, 0x00, 0x00);
        case '-': return pick5(col, 0x08, 0x08, 0x08, 0x08, 0x08);
        case '<': return pick5(col, 0x08, 0x14, 0x22, 0x41, 0x00);
        case '>': return pick5(col, 0x41, 0x22, 0x14, 0x08, 0x00);
        case '|': return pick5(col, 0x00, 0x00, 0x7F, 0x00, 0x00);
        default:  return 0x00;
    }
}

void twi_start(uint8_t sla_w) {
    TWCR = (1 << TWINT) | (1 << TWSTA) | (1 << TWEN);
    while (!(TWCR & (1 << TWINT)));
    TWDR = sla_w;
    TWCR = (1 << TWINT) | (1 << TWEN);
    while (!(TWCR & (1 << TWINT)));
}

void twi_write(uint8_t data) {
    TWDR = data;
    TWCR = (1 << TWINT) | (1 << TWEN);
    while (!(TWCR & (1 << TWINT)));
}

void twi_stop(void) {
    TWCR = (1 << TWINT) | (1 << TWSTO) | (1 << TWEN);
}

void oled_set_page_col(uint8_t page, uint8_t col) {
    twi_start(0x78);
    twi_write(0x00);
    twi_write(0x21); twi_write(col); twi_write(127);
    twi_write(0x22); twi_write(page); twi_write(page);
    twi_stop();
}

void oled_putc_stream(uint8_t ch) {
    for (uint8_t c = 0; c < 5; c++) twi_write(font5x7_col(ch, c));
    twi_write(0x00);
}

void oled_pad_to_end(uint8_t chars_written) {
    uint8_t rem = 128 - (chars_written * 6);
    for (uint8_t i = 0; i < rem; i++) twi_write(0x00);
}

void oled_init_and_header(void) {
    PRR &= ~(1 << PRTWI);
    TWSR = 0x00;
    TWBR = 12; // 400 kHz TWI @ 16 MHz F_CPU
    twi_start(0x78);
    twi_write(0x00);
    twi_write(0xAE); twi_write(0x20); twi_write(0x00);
    twi_write(0x8D); twi_write(0x14); twi_write(0xAF);
    twi_stop();

    oled_set_page_col(0, 0);
    twi_start(0x78); twi_write(0x40);
    oled_putc_stream('P'); oled_putc_stream('R'); oled_putc_stream('E'); oled_putc_stream('S');
    oled_putc_stream('S'); oled_putc_stream('U'); oled_putc_stream('R'); oled_putc_stream('E');
    oled_putc_stream(' '); oled_putc_stream('0'); oled_putc_stream('-'); oled_putc_stream('4');
    oled_putc_stream('5'); oled_putc_stream('0');
    oled_pad_to_end(14);
    twi_stop();
}

void oled_update_screen(uint16_t cur_p, uint8_t low_alarm, uint8_t rapid_drop) {
    PRR &= ~(1 << PRTWI);
    uint8_t d2 = '0' + (cur_p / 100);
    uint8_t d1 = '0' + ((cur_p / 10) % 10);
    uint8_t d0 = '0' + (cur_p % 10);
    oled_set_page_col(2, 0);
    twi_start(0x78); twi_write(0x40);
    oled_putc_stream('P'); oled_putc_stream(':'); oled_putc_stream(' ');
    oled_putc_stream(d2); oled_putc_stream(d1); oled_putc_stream(d0);
    oled_putc_stream(' '); oled_putc_stream('K'); oled_putc_stream('P'); oled_putc_stream('A');
    oled_pad_to_end(10);
    twi_stop();

    uint8_t fill_col = 2 + (uint8_t)(((uint32_t)cur_p * 124UL) / 450UL);
    oled_set_page_col(4, 0);
    twi_start(0x78); twi_write(0x40);
    for (uint8_t x = 0; x < 128; x++) {
        if (x == 0 || x == 127) twi_write(0x7E);
        else if (x == 51) twi_write(0xFF); // 180 kPa alarm marker
        else if (x <= fill_col && x >= 2) twi_write(0x7E);
        else twi_write(0x42);
    }
    twi_stop();

    oled_set_page_col(6, 0);
    twi_start(0x78); twi_write(0x40);
    if (rapid_drop) {
        oled_putc_stream('A'); oled_putc_stream('L'); oled_putc_stream('A'); oled_putc_stream('R');
        oled_putc_stream('M'); oled_putc_stream(':'); oled_putc_stream(' '); oled_putc_stream('D');
        oled_putc_stream('R'); oled_putc_stream('O'); oled_putc_stream('P'); oled_putc_stream('>');
        oled_putc_stream('2'); oled_putc_stream('0');
        oled_pad_to_end(14);
    } else if (low_alarm) {
        if (cur_p >= LOW_ALARM_KPA) {
            oled_putc_stream('H'); oled_putc_stream('O'); oled_putc_stream('L'); oled_putc_stream('D');
            oled_putc_stream(' '); oled_putc_stream('C'); oled_putc_stream('L'); oled_putc_stream('R');
            oled_putc_stream(' '); oled_putc_stream('>'); oled_putc_stream('1'); oled_putc_stream('9');
            oled_putc_stream('0'); oled_putc_stream(' ');
            oled_pad_to_end(14);
        } else {
            oled_putc_stream('A'); oled_putc_stream('L'); oled_putc_stream('A'); oled_putc_stream('R');
            oled_putc_stream('M'); oled_putc_stream(':'); oled_putc_stream(' '); oled_putc_stream('L');
            oled_putc_stream('O'); oled_putc_stream('W'); oled_putc_stream('<'); oled_putc_stream('1');
            oled_putc_stream('8'); oled_putc_stream('0');
            oled_pad_to_end(14);
        }
    } else {
        oled_putc_stream('S'); oled_putc_stream('T'); oled_putc_stream('A'); oled_putc_stream('T');
        oled_putc_stream('U'); oled_putc_stream('S'); oled_putc_stream(':'); oled_putc_stream(' ');
        oled_putc_stream('O'); oled_putc_stream('K'); oled_putc_stream(' '); oled_putc_stream('W');
        oled_putc_stream('D'); oled_putc_stream('T');
        oled_pad_to_end(14);
    }
    twi_stop();
    PRR |= (1 << PRTWI);
}

uint8_t crc8_compute(void) {
    uint8_t crc = 0x00;
    for (uint8_t i = 0; i < 7; i++) {
        crc ^= pkt[i];
        for (uint8_t b = 0; b < 8; b++) {
            if (crc & 0x80) crc = ((crc << 1) ^ 0x07) & 0xFF;
            else crc = (crc << 1) & 0xFF;
        }
    }
    return crc;
}

void uart_init_9600(void) {
    UBRR0H = 0;
    UBRR0L = 103;
    UCSR0B = (1 << TXEN0);
    UCSR0C = (1 << UCSZ01) | (1 << UCSZ00);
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
    for (uint8_t i = 0; i < 8; i++) uart_send_byte(pkt[i]);
    while (!(UCSR0A & (1 << TXC0)));
}

uint16_t adc_read_a0(void) {
    PRR &= ~(1 << PRADC);
    ADMUX = (1 << REFS0);
    ADCSRA = (1 << ADEN) | (1 << ADPS2) | (1 << ADPS1) | (1 << ADPS0);
    ADCSRA |= (1 << ADSC);
    while (ADCSRA & (1 << ADSC));
    uint16_t raw = ADC;
    ADCSRA &= ~(1 << ADEN);
    PRR |= (1 << PRADC);
    return raw;
}

void wdt_init_1s(void) {
    cli();
    wdt_reset();
    MCUSR &= ~(1 << WDRF);
    WDTCSR |= (1 << WDCE) | (1 << WDE);
    WDTCSR = (1 << WDIE) | (1 << WDP2) | (1 << WDP1);
    sei();
}

void enter_power_down(void) {
    PRR |= (1 << PRUSART0) | (1 << PRTWI);
    set_sleep_mode(SLEEP_MODE_PWR_DOWN);
    sleep_enable();
    sleep_bod_disable();
    sei();
    sleep_cpu();
    sleep_disable();
}

int main(void) {
    DDRB |= (1 << PB5) | (1 << PB0);
    PORTB &= ~((1 << PB5) | (1 << PB0));
    PRR |= (1 << PRSPI) | (1 << PRTIM0) | (1 << PRTIM1) | (1 << PRTIM2);

    uart_init_9600();
    oled_init_and_header();
    wdt_init_1s();

    uint16_t raw0 = adc_read_a0();
    uint16_t prev_p = (uint16_t)(((uint32_t)raw0 * 450UL) / 1023UL);
    uint8_t low_alarm = (prev_p < LOW_ALARM_KPA) ? 1 : 0;
    uint8_t sec_cnt = 0;
    uint8_t seq = 0;

    if (low_alarm) PORTB |= (1 << PB5) | (1 << PB0);
    oled_update_screen(prev_p, low_alarm, 0);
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

        oled_update_screen(cur_p, low_alarm, rapid_drop);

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
