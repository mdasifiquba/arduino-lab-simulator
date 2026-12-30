package com.example.mycompose.simulator.engine

enum class TokenType {
    IDENT,
    INT_LIT,
    FLOAT_LIT,
    STRING_LIT,
    CHAR_LIT,
    LPAREN,
    RPAREN,
    LBRACE,
    RBRACE,
    LBRACKET,
    RBRACKET,
    SEMICOLON,
    COMMA,
    DOT,
    COLON,
    QUESTION,
    PLUS,
    MINUS,
    STAR,
    SLASH,
    PERCENT,
    PLUS_PLUS,
    MINUS_MINUS,
    ASSIGN,
    PLUS_ASSIGN,
    MINUS_ASSIGN,
    STAR_ASSIGN,
    SLASH_ASSIGN,
    BIT_OR_ASSIGN,
    BIT_AND_ASSIGN,
    BIT_XOR_ASSIGN,
    EQ,
    NEQ,
    LT,
    LTE,
    GT,
    GTE,
    AND,
    OR,
    NOT,
    BIT_AND,
    BIT_OR,
    BIT_XOR,
    BIT_NOT,
    SHL,
    SHR,
    EOF
}

data class Token(
    val type: TokenType,
    val text: String,
    val line: Int
)

class ArduinoParseException(message: String, val line: Int) : RuntimeException("Line $line: $message")

object ArduinoLexer {
    fun tokenize(source: String): List<Token> {
        val defines = mutableMapOf<String, String>()
        val cleaned = preprocess(source, defines)
        val rawTokens = lexRaw(cleaned)
        if (defines.isEmpty()) return rawTokens

        // Single-pass macro expansion for #define constants
        val expanded = mutableListOf<Token>()
        for (tok in rawTokens) {
            val replacement = if (tok.type == TokenType.IDENT) defines[tok.text] else null
            if (replacement != null) {
                val repTokens = lexRaw(replacement).dropLast(1) // drop EOF
                repTokens.forEach { expanded.add(it.copy(line = tok.line)) }
            } else {
                expanded.add(tok)
            }
        }
        return expanded
    }

    private fun preprocess(source: String, defines: MutableMap<String, String>): String {
        val out = StringBuilder()
        var inBlockComment = false
        val lines = source.lines()
        for (rawLine in lines) {
            var line = stripBlockComments(rawLine, inBlockComment).also {
                inBlockComment = it.second
            }.first
            val lineCommentIdx = findLineCommentOutsideStrings(line)
            if (lineCommentIdx >= 0) {
                line = line.substring(0, lineCommentIdx)
            }
            val trimmed = line.trim()
            if (trimmed.startsWith("#")) {
                if (trimmed.startsWith("#define")) {
                    val rest = trimmed.removePrefix("#define").trim()
                    val parts = rest.split(Regex("\\s+"), limit = 2)
                    if (parts.isNotEmpty() && parts[0].isNotBlank()) {
                        defines[parts[0]] = parts.getOrNull(1)?.trim() ?: "1"
                    }
                }
                // Preserve line numbers
                out.append('\n')
            } else {
                out.append(line).append('\n')
            }
        }
        return out.toString()
    }

    private fun stripBlockComments(line: String, startInComment: Boolean): Pair<String, Boolean> {
        val sb = StringBuilder()
        var i = 0
        var inComment = startInComment
        var inStr = false
        while (i < line.length) {
            if (inComment) {
                if (i + 1 < line.length && line[i] == '*' && line[i + 1] == '/') {
                    inComment = false
                    i += 2
                } else {
                    i++
                }
            } else {
                val c = line[i]
                if (c == '"' && (i == 0 || line[i - 1] != '\\')) inStr = !inStr
                if (!inStr && i + 1 < line.length && c == '/' && line[i + 1] == '*') {
                    inComment = true
                    i += 2
                } else {
                    sb.append(c)
                    i++
                }
            }
        }
        return Pair(sb.toString(), inComment)
    }

    private fun findLineCommentOutsideStrings(line: String): Int {
        var inStr = false
        var inChar = false
        var i = 0
        while (i < line.length - 1) {
            val c = line[i]
            if (c == '"' && !inChar && (i == 0 || line[i - 1] != '\\')) inStr = !inStr
            else if (c == '\'' && !inStr && (i == 0 || line[i - 1] != '\\')) inChar = !inChar
            else if (!inStr && !inChar && c == '/' && line[i + 1] == '/') return i
            i++
        }
        return -1
    }

    private fun lexRaw(src: String): List<Token> {
        val tokens = mutableListOf<Token>()
        var i = 0
        var line = 1
        while (i < src.length) {
            val c = src[i]
            when {
                c == '\n' -> {
                    line++
                    i++
                }
                c.isWhitespace() -> i++
                c == '"' -> {
                    i++
                    val sb = StringBuilder()
                    while (i < src.length && src[i] != '"') {
                        if (src[i] == '\\' && i + 1 < src.length) {
                            i++
                            when (src[i]) {
                                'n' -> sb.append('\n')
                                't' -> sb.append('\t')
                                'r' -> sb.append('\r')
                                '\\' -> sb.append('\\')
                                '"' -> sb.append('"')
                                else -> sb.append(src[i])
                            }
                        } else {
                            sb.append(src[i])
                        }
                        i++
                    }
                    if (i < src.length) i++
                    tokens.add(Token(TokenType.STRING_LIT, sb.toString(), line))
                }
                c == '\'' -> {
                    i++
                    var ch = '\u0000'
                    if (i < src.length) {
                        if (src[i] == '\\' && i + 1 < src.length) {
                            i++
                            ch = when (src[i]) {
                                'n' -> '\n'
                                't' -> '\t'
                                '0' -> '\u0000'
                                else -> src[i]
                            }
                        } else {
                            ch = src[i]
                        }
                        i++
                    }
                    if (i < src.length && src[i] == '\'') i++
                    tokens.add(Token(TokenType.CHAR_LIT, ch.code.toString(), line))
                }
                c.isDigit() -> {
                    val start = i
                    var isFloat = false
                    if (c == '0' && i + 1 < src.length && (src[i + 1] == 'x' || src[i + 1] == 'X')) {
                        i += 2
                        while (i < src.length && (src[i].isDigit() || src[i].lowercaseChar() in 'a'..'f')) i++
                        val hexRaw = src.substring(start, i)
                        while (i < src.length && src[i].lowercaseChar() in listOf('u', 'l')) i++
                        tokens.add(Token(TokenType.INT_LIT, hexRaw, line))
                    } else if (c == '0' && i + 1 < src.length && (src[i + 1] == 'b' || src[i + 1] == 'B')) {
                        i += 2
                        while (i < src.length && (src[i] == '0' || src[i] == '1')) i++
                        val binRaw = src.substring(start, i)
                        while (i < src.length && src[i].lowercaseChar() in listOf('u', 'l')) i++
                        tokens.add(Token(TokenType.INT_LIT, binRaw, line))
                    } else {
                        while (i < src.length && src[i].isDigit()) i++
                        if (i < src.length && src[i] == '.') {
                            isFloat = true
                            i++
                            while (i < src.length && src[i].isDigit()) i++
                        }
                        // Suffixes like UL, L, f
                        while (i < src.length && src[i].lowercaseChar() in listOf('u', 'l', 'f')) {
                            if (src[i].lowercaseChar() == 'f') isFloat = true
                            i++
                        }
                        val raw = src.substring(start, i).trimEnd('u', 'U', 'l', 'L', 'f', 'F')
                        tokens.add(
                            Token(
                                if (isFloat) TokenType.FLOAT_LIT else TokenType.INT_LIT,
                                raw,
                                line
                            )
                        )
                    }
                }
                c.isLetter() || c == '_' -> {
                    val start = i
                    while (i < src.length && (src[i].isLetterOrDigit() || src[i] == '_')) i++
                    tokens.add(Token(TokenType.IDENT, src.substring(start, i), line))
                }
                else -> {
                    val two = if (i + 1 < src.length) src.substring(i, i + 2) else ""
                    val matchedTwo = when (two) {
                        "++" -> TokenType.PLUS_PLUS
                        "--" -> TokenType.MINUS_MINUS
                        "+=" -> TokenType.PLUS_ASSIGN
                        "-=" -> TokenType.MINUS_ASSIGN
                        "*=" -> TokenType.STAR_ASSIGN
                        "/=" -> TokenType.SLASH_ASSIGN
                        "|=" -> TokenType.BIT_OR_ASSIGN
                        "&=" -> TokenType.BIT_AND_ASSIGN
                        "^=" -> TokenType.BIT_XOR_ASSIGN
                        "==" -> TokenType.EQ
                        "!=" -> TokenType.NEQ
                        "<=" -> TokenType.LTE
                        ">=" -> TokenType.GTE
                        "&&" -> TokenType.AND
                        "||" -> TokenType.OR
                        "<<" -> TokenType.SHL
                        ">>" -> TokenType.SHR
                        else -> null
                    }
                    if (matchedTwo != null) {
                        tokens.add(Token(matchedTwo, two, line))
                        i += 2
                    } else {
                        val one = when (c) {
                            '(' -> TokenType.LPAREN
                            ')' -> TokenType.RPAREN
                            '{' -> TokenType.LBRACE
                            '}' -> TokenType.RBRACE
                            '[' -> TokenType.LBRACKET
                            ']' -> TokenType.RBRACKET
                            ';' -> TokenType.SEMICOLON
                            ',' -> TokenType.COMMA
                            '.' -> TokenType.DOT
                            ':' -> TokenType.COLON
                            '?' -> TokenType.QUESTION
                            '+' -> TokenType.PLUS
                            '-' -> TokenType.MINUS
                            '*' -> TokenType.STAR
                            '/' -> TokenType.SLASH
                            '%' -> TokenType.PERCENT
                            '=' -> TokenType.ASSIGN
                            '<' -> TokenType.LT
                            '>' -> TokenType.GT
                            '!' -> TokenType.NOT
                            '&' -> TokenType.BIT_AND
                            '|' -> TokenType.BIT_OR
                            '^' -> TokenType.BIT_XOR
                            '~' -> TokenType.BIT_NOT
                            else -> null
                        }
                        if (one != null) {
                            tokens.add(Token(one, c.toString(), line))
                        }
                        i++
                    }
                }
            }
        }
        tokens.add(Token(TokenType.EOF, "", line))
        return tokens
    }
}
