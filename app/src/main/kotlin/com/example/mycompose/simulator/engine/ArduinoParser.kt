package com.example.mycompose.simulator.engine

class ArduinoParser(private val tokens: List<Token>) {
    private var pos = 0

    private val primitiveTypes = setOf(
        "void", "int", "long", "short", "byte", "char", "float", "double",
        "bool", "boolean", "String", "uint8_t", "uint16_t", "uint32_t",
        "int8_t", "int16_t", "int32_t", "size_t", "word"
    )

    private val objectTypes = setOf(
        "Stepper", "Servo", "LiquidCrystal", "LiquidCrystal_I2C",
        "Adafruit_SSD1306", "Adafruit_ILI9341", "TFT_eSPI", "Adafruit_PCD8544",
        "TM1637Display", "Adafruit_NeoPixel", "LedControl", "DHT",
        "Adafruit_BMP085", "Adafruit_BMP180"
    )

    private val qualifiers = setOf("const", "unsigned", "signed", "static", "volatile")

    fun parseProgram(): ArduinoProgram {
        val globals = mutableListOf<Stmt.VarDecl>()
        val functions = mutableMapOf<String, FuncDecl>()

        while (!isAtEnd()) {
            if (match(TokenType.SEMICOLON)) continue
            val decl = parseTopLevelDecl()
            when (decl) {
                is FuncDecl -> functions[decl.name] = decl
                is List<*> -> decl.filterIsInstance<Stmt.VarDecl>().forEach { globals.add(it) }
            }
        }
        return ArduinoProgram(globals, functions)
    }

    private fun parseTopLevelDecl(): Any {
        if (peek().type == TokenType.IDENT && peek().text == "ISR") {
            advance() // ISR
            consume(TokenType.LPAREN, "Expected '(' after ISR")
            val vect = consume(TokenType.IDENT, "Expected interrupt vector name").text
            consume(TokenType.RPAREN, "Expected ')' after interrupt vector")
            val body = parseBlock()
            return FuncDecl("void", "ISR_$vect", emptyList(), body)
        }
        val typeName = parseTypeName()
        val nameTok = consume(TokenType.IDENT, "Expected identifier after type '$typeName'")

        // Function declaration: type name(...) { ... }
        if (check(TokenType.LPAREN) && !objectTypes.contains(typeName)) {
            consume(TokenType.LPAREN, "Expected '('")
            val params = mutableListOf<ParamDecl>()
            if (!check(TokenType.RPAREN)) {
                do {
                    val pType = parseTypeName()
                    val pName = if (check(TokenType.IDENT)) advance().text else "arg${params.size}"
                    if (match(TokenType.LBRACKET)) {
                        if (!check(TokenType.RBRACKET)) parseExpr()
                        consume(TokenType.RBRACKET, "Expected ']'")
                    }
                    params.add(ParamDecl(pType, pName))
                } while (match(TokenType.COMMA))
            }
            consume(TokenType.RPAREN, "Expected ')'")
            if (match(TokenType.SEMICOLON)) {
                // Forward prototype declaration
                return emptyList<Stmt.VarDecl>()
            }
            val body = parseBlock()
            return FuncDecl(typeName, nameTok.text, params, body)
        }

        // Global variable or object declaration(s)
        return parseVarDeclRest(typeName, nameTok.text)
    }

    private fun isTypeStart(): Boolean {
        val tok = peek()
        if (tok.type != TokenType.IDENT) return false
        return tok.text in qualifiers || tok.text in primitiveTypes || tok.text in objectTypes
    }

    private fun parseTypeName(): String {
        val parts = mutableListOf<String>()
        while (peek().type == TokenType.IDENT && peek().text in qualifiers) {
            parts.add(advance().text)
        }
        val base = consume(TokenType.IDENT, "Expected type name").text
        parts.add(base)
        // Handle "unsigned long", "long long", etc.
        if ((base == "long" || base == "short") && peek().type == TokenType.IDENT && peek().text in primitiveTypes) {
            parts.add(advance().text)
        }
        return parts.last()
    }

    private fun parseVarDeclRest(typeName: String, firstName: String): List<Stmt.VarDecl> {
        val decls = mutableListOf<Stmt.VarDecl>()
        var currentName = firstName
        while (true) {
            var isArray = false
            var arraySize: Expr? = null
            if (match(TokenType.LBRACKET)) {
                isArray = true
                if (!check(TokenType.RBRACKET)) {
                    arraySize = parseExpr()
                }
                consume(TokenType.RBRACKET, "Expected ']'")
            }

            var ctorArgs: List<Expr>? = null
            var init: Expr? = null
            if (match(TokenType.LPAREN)) {
                val args = mutableListOf<Expr>()
                if (!check(TokenType.RPAREN)) {
                    do {
                        args.add(parseExpr())
                    } while (match(TokenType.COMMA))
                }
                consume(TokenType.RPAREN, "Expected ')'")
                ctorArgs = args
            } else if (match(TokenType.ASSIGN)) {
                init = if (check(TokenType.LBRACE)) {
                    parseArrayInit()
                } else {
                    parseExpr()
                }
            }

            decls.add(
                Stmt.VarDecl(
                    typeName = typeName,
                    name = currentName,
                    isArray = isArray,
                    arraySize = arraySize,
                    initializer = init,
                    ctorArgs = ctorArgs
                )
            )
            if (!match(TokenType.COMMA)) break
            currentName = consume(TokenType.IDENT, "Expected variable name").text
        }
        consume(TokenType.SEMICOLON, "Expected ';' after declaration")
        return decls
    }

    private fun parseArrayInit(): Expr.ArrayInit {
        consume(TokenType.LBRACE, "Expected '{'")
        val elements = mutableListOf<Expr>()
        if (!check(TokenType.RBRACE)) {
            do {
                if (check(TokenType.RBRACE)) break
                elements.add(parseExpr())
            } while (match(TokenType.COMMA))
        }
        consume(TokenType.RBRACE, "Expected '}'")
        return Expr.ArrayInit(elements)
    }

    private fun parseBlock(): Stmt.Block {
        consume(TokenType.LBRACE, "Expected '{'")
        val stmts = mutableListOf<Stmt>()
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            stmts.add(parseStmt())
        }
        consume(TokenType.RBRACE, "Expected '}'")
        return Stmt.Block(stmts)
    }

    private fun parseStmt(): Stmt {
        if (match(TokenType.SEMICOLON)) return Stmt.Empty
        if (check(TokenType.LBRACE)) return parseBlock()
        if (peek().type == TokenType.IDENT) {
            when (peek().text) {
                "if" -> return parseIf()
                "while" -> return parseWhile()
                "do" -> return parseDoWhile()
                "for" -> return parseFor()
                "switch" -> return parseSwitch()
                "return" -> {
                    advance()
                    val value = if (!check(TokenType.SEMICOLON)) parseExpr() else null
                    consume(TokenType.SEMICOLON, "Expected ';' after return")
                    return Stmt.Return(value)
                }
                "break" -> {
                    advance()
                    consume(TokenType.SEMICOLON, "Expected ';' after break")
                    return Stmt.Break
                }
                "continue" -> {
                    advance()
                    consume(TokenType.SEMICOLON, "Expected ';' after continue")
                    return Stmt.Continue
                }
            }
        }

        if (isTypeStart()) {
            val typeName = parseTypeName()
            val name = consume(TokenType.IDENT, "Expected variable name").text
            val decls = parseVarDeclRest(typeName, name)
            return if (decls.size == 1) decls[0] else Stmt.Block(decls)
        }

        val expr = parseExpr()
        consume(TokenType.SEMICOLON, "Expected ';' after expression")
        return Stmt.ExprStmt(expr)
    }

    private fun parseIf(): Stmt {
        advance() // if
        consume(TokenType.LPAREN, "Expected '(' after 'if'")
        val cond = parseExpr()
        consume(TokenType.RPAREN, "Expected ')'")
        val thenBranch = parseStmt()
        val elseBranch = if (peek().type == TokenType.IDENT && peek().text == "else") {
            advance()
            parseStmt()
        } else null
        return Stmt.If(cond, thenBranch, elseBranch)
    }

    private fun parseWhile(): Stmt {
        advance()
        consume(TokenType.LPAREN, "Expected '('")
        val cond = parseExpr()
        consume(TokenType.RPAREN, "Expected ')'")
        return Stmt.While(cond, parseStmt())
    }

    private fun parseDoWhile(): Stmt {
        advance()
        val body = parseStmt()
        if (peek().type != TokenType.IDENT || peek().text != "while") {
            throw ArduinoParseException("Expected 'while' after 'do' block", peek().line)
        }
        advance()
        consume(TokenType.LPAREN, "Expected '('")
        val cond = parseExpr()
        consume(TokenType.RPAREN, "Expected ')'")
        consume(TokenType.SEMICOLON, "Expected ';'")
        return Stmt.DoWhile(body, cond)
    }

    private fun parseFor(): Stmt {
        advance()
        consume(TokenType.LPAREN, "Expected '(' after 'for'")
        val init: Stmt? = when {
            match(TokenType.SEMICOLON) -> null
            isTypeStart() -> {
                val typeName = parseTypeName()
                val name = consume(TokenType.IDENT, "Expected variable name").text
                val decls = parseVarDeclRest(typeName, name)
                if (decls.size == 1) decls[0] else Stmt.Block(decls)
            }
            else -> {
                val e = parseExpr()
                consume(TokenType.SEMICOLON, "Expected ';'")
                Stmt.ExprStmt(e)
            }
        }
        val cond = if (!check(TokenType.SEMICOLON)) parseExpr() else null
        consume(TokenType.SEMICOLON, "Expected ';' after for condition")
        val update = if (!check(TokenType.RPAREN)) parseExpr() else null
        consume(TokenType.RPAREN, "Expected ')' after for clauses")
        val body = parseStmt()
        return Stmt.For(init, cond, update, body)
    }

    private fun parseSwitch(): Stmt {
        advance()
        consume(TokenType.LPAREN, "Expected '('")
        val expr = parseExpr()
        consume(TokenType.RPAREN, "Expected ')'")
        consume(TokenType.LBRACE, "Expected '{'")
        val cases = mutableListOf<Stmt.SwitchCase>()
        while (!check(TokenType.RBRACE) && !isAtEnd()) {
            if (peek().type == TokenType.IDENT && peek().text == "case") {
                advance()
                val caseVal = parseExpr()
                consume(TokenType.COLON, "Expected ':'")
                val stmts = mutableListOf<Stmt>()
                while (!check(TokenType.RBRACE) && !(peek().type == TokenType.IDENT && (peek().text == "case" || peek().text == "default"))) {
                    stmts.add(parseStmt())
                }
                cases.add(Stmt.SwitchCase(caseVal, stmts))
            } else if (peek().type == TokenType.IDENT && peek().text == "default") {
                advance()
                consume(TokenType.COLON, "Expected ':'")
                val stmts = mutableListOf<Stmt>()
                while (!check(TokenType.RBRACE) && !(peek().type == TokenType.IDENT && (peek().text == "case" || peek().text == "default"))) {
                    stmts.add(parseStmt())
                }
                cases.add(Stmt.SwitchCase(null, stmts))
            } else {
                advance()
            }
        }
        consume(TokenType.RBRACE, "Expected '}'")
        return Stmt.Switch(expr, cases)
    }

    private fun parseExpr(): Expr = parseAssign()

    private fun parseAssign(): Expr {
        val left = parseTernary()
        val op = when {
            match(TokenType.ASSIGN) -> "="
            match(TokenType.PLUS_ASSIGN) -> "+="
            match(TokenType.MINUS_ASSIGN) -> "-="
            match(TokenType.STAR_ASSIGN) -> "*="
            match(TokenType.SLASH_ASSIGN) -> "/="
            match(TokenType.BIT_OR_ASSIGN) -> "|="
            match(TokenType.BIT_AND_ASSIGN) -> "&="
            match(TokenType.BIT_XOR_ASSIGN) -> "^="
            else -> null
        }
        if (op != null) {
            val right = parseAssign()
            return Expr.Assign(left, op, right)
        }
        return left
    }

    private fun parseTernary(): Expr {
        val cond = parseLogicalOr()
        if (match(TokenType.QUESTION)) {
            val thenExpr = parseExpr()
            consume(TokenType.COLON, "Expected ':' in ternary expression")
            val elseExpr = parseTernary()
            return Expr.Ternary(cond, thenExpr, elseExpr)
        }
        return cond
    }

    private fun parseLogicalOr(): Expr {
        var expr = parseLogicalAnd()
        while (match(TokenType.OR)) {
            expr = Expr.Binary(expr, "||", parseLogicalAnd())
        }
        return expr
    }

    private fun parseLogicalAnd(): Expr {
        var expr = parseBitOr()
        while (match(TokenType.AND)) {
            expr = Expr.Binary(expr, "&&", parseBitOr())
        }
        return expr
    }

    private fun parseBitOr(): Expr {
        var expr = parseBitXor()
        while (match(TokenType.BIT_OR)) {
            expr = Expr.Binary(expr, "|", parseBitXor())
        }
        return expr
    }

    private fun parseBitXor(): Expr {
        var expr = parseBitAnd()
        while (match(TokenType.BIT_XOR)) {
            expr = Expr.Binary(expr, "^", parseBitAnd())
        }
        return expr
    }

    private fun parseBitAnd(): Expr {
        var expr = parseEquality()
        while (match(TokenType.BIT_AND)) {
            expr = Expr.Binary(expr, "&", parseEquality())
        }
        return expr
    }

    private fun parseEquality(): Expr {
        var expr = parseRelational()
        while (true) {
            expr = when {
                match(TokenType.EQ) -> Expr.Binary(expr, "==", parseRelational())
                match(TokenType.NEQ) -> Expr.Binary(expr, "!=", parseRelational())
                else -> return expr
            }
        }
    }

    private fun parseRelational(): Expr {
        var expr = parseShift()
        while (true) {
            expr = when {
                match(TokenType.LT) -> Expr.Binary(expr, "<", parseShift())
                match(TokenType.LTE) -> Expr.Binary(expr, "<=", parseShift())
                match(TokenType.GT) -> Expr.Binary(expr, ">", parseShift())
                match(TokenType.GTE) -> Expr.Binary(expr, ">=", parseShift())
                else -> return expr
            }
        }
    }

    private fun parseShift(): Expr {
        var expr = parseAdditive()
        while (true) {
            expr = when {
                match(TokenType.SHL) -> Expr.Binary(expr, "<<", parseAdditive())
                match(TokenType.SHR) -> Expr.Binary(expr, ">>", parseAdditive())
                else -> return expr
            }
        }
    }

    private fun parseAdditive(): Expr {
        var expr = parseMultiplicative()
        while (true) {
            expr = when {
                match(TokenType.PLUS) -> Expr.Binary(expr, "+", parseMultiplicative())
                match(TokenType.MINUS) -> Expr.Binary(expr, "-", parseMultiplicative())
                else -> return expr
            }
        }
    }

    private fun parseMultiplicative(): Expr {
        var expr = parseUnary()
        while (true) {
            expr = when {
                match(TokenType.STAR) -> Expr.Binary(expr, "*", parseUnary())
                match(TokenType.SLASH) -> Expr.Binary(expr, "/", parseUnary())
                match(TokenType.PERCENT) -> Expr.Binary(expr, "%", parseUnary())
                else -> return expr
            }
        }
    }

    private fun parseUnary(): Expr {
        // C-style cast e.g. (int)x or (float)y
        if (check(TokenType.LPAREN) && pos + 2 < tokens.size &&
            tokens[pos + 1].type == TokenType.IDENT &&
            tokens[pos + 1].text in primitiveTypes &&
            tokens[pos + 2].type == TokenType.RPAREN
        ) {
            advance() // (
            val targetType = advance().text
            advance() // )
            return Expr.Cast(targetType, parseUnary())
        }
        return when {
            match(TokenType.NOT) -> Expr.Unary("!", parseUnary())
            match(TokenType.MINUS) -> Expr.Unary("-", parseUnary())
            match(TokenType.PLUS) -> parseUnary()
            match(TokenType.BIT_NOT) -> Expr.Unary("~", parseUnary())
            match(TokenType.PLUS_PLUS) -> Expr.Unary("++", parseUnary())
            match(TokenType.MINUS_MINUS) -> Expr.Unary("--", parseUnary())
            else -> parsePostfix()
        }
    }

    private fun parsePostfix(): Expr {
        var expr = parsePrimary()
        while (true) {
            expr = when {
                match(TokenType.LPAREN) -> {
                    val args = mutableListOf<Expr>()
                    if (!check(TokenType.RPAREN)) {
                        do {
                            args.add(parseExpr())
                        } while (match(TokenType.COMMA))
                    }
                    consume(TokenType.RPAREN, "Expected ')' after arguments")
                    Expr.Call(expr, args)
                }
                match(TokenType.LBRACKET) -> {
                    val idx = parseExpr()
                    consume(TokenType.RBRACKET, "Expected ']'")
                    Expr.IndexAccess(expr, idx)
                }
                match(TokenType.DOT) -> {
                    val member = consume(TokenType.IDENT, "Expected member name after '.'").text
                    Expr.MemberAccess(expr, member)
                }
                match(TokenType.PLUS_PLUS) -> Expr.Postfix("++", expr)
                match(TokenType.MINUS_MINUS) -> Expr.Postfix("--", expr)
                else -> return expr
            }
        }
    }

    private fun parsePrimary(): Expr {
        val tok = peek()
        return when (tok.type) {
            TokenType.INT_LIT -> {
                advance()
                val text = tok.text
                val value = when {
                    text.startsWith("0x", ignoreCase = true) -> text.substring(2).toLongOrNull(16) ?: 0L
                    text.startsWith("0b", ignoreCase = true) -> text.substring(2).toLongOrNull(2) ?: 0L
                    else -> text.toLongOrNull() ?: 0L
                }
                Expr.IntLit(value)
            }
            TokenType.FLOAT_LIT -> {
                advance()
                Expr.FloatLit(tok.text.toDoubleOrNull() ?: 0.0)
            }
            TokenType.CHAR_LIT -> {
                advance()
                Expr.IntLit(tok.text.toLongOrNull() ?: 0L)
            }
            TokenType.STRING_LIT -> {
                advance()
                Expr.StringLit(tok.text)
            }
            TokenType.IDENT -> {
                advance()
                when (tok.text) {
                    "true" -> Expr.BoolLit(true)
                    "false" -> Expr.BoolLit(false)
                    else -> Expr.Ident(tok.text)
                }
            }
            TokenType.LPAREN -> {
                advance()
                val expr = parseExpr()
                consume(TokenType.RPAREN, "Expected ')'")
                expr
            }
            else -> throw ArduinoParseException("Unexpected token '${tok.text}'", tok.line)
        }
    }

    private fun peek(): Token = tokens.getOrElse(pos) { tokens.last() }
    private fun isAtEnd(): Boolean = peek().type == TokenType.EOF
    private fun check(type: TokenType): Boolean = peek().type == type
    private fun advance(): Token {
        val t = peek()
        if (!isAtEnd()) pos++
        return t
    }
    private fun match(type: TokenType): Boolean {
        if (check(type)) {
            advance()
            return true
        }
        return false
    }
    private fun consume(type: TokenType, message: String): Token {
        if (check(type)) return advance()
        throw ArduinoParseException("$message (got '${peek().text}')", peek().line)
    }

    companion object {
        fun parse(source: String): ArduinoProgram {
            val tokens = ArduinoLexer.tokenize(source)
            return ArduinoParser(tokens).parseProgram()
        }
    }
}
