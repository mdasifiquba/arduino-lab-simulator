package com.example.mycompose.simulator.engine

sealed interface Expr {
    data class IntLit(val value: Long) : Expr
    data class FloatLit(val value: Double) : Expr
    data class StringLit(val value: String) : Expr
    data class BoolLit(val value: Boolean) : Expr
    data class Ident(val name: String) : Expr
    data class ArrayInit(val elements: List<Expr>) : Expr
    data class IndexAccess(val target: Expr, val index: Expr) : Expr
    data class MemberAccess(val target: Expr, val member: String) : Expr
    data class Call(val callee: Expr, val args: List<Expr>) : Expr
    data class Unary(val op: String, val operand: Expr) : Expr
    data class Postfix(val op: String, val operand: Expr) : Expr
    data class Binary(val left: Expr, val op: String, val right: Expr) : Expr
    data class Assign(val target: Expr, val op: String, val value: Expr) : Expr
    data class Ternary(val cond: Expr, val thenExpr: Expr, val elseExpr: Expr) : Expr
    data class Cast(val targetType: String, val expr: Expr) : Expr
}

sealed interface Stmt {
    data class Block(val statements: List<Stmt>) : Stmt
    data class VarDecl(
        val typeName: String,
        val name: String,
        val isArray: Boolean = false,
        val arraySize: Expr? = null,
        val initializer: Expr? = null,
        val ctorArgs: List<Expr>? = null
    ) : Stmt
    data class ExprStmt(val expr: Expr) : Stmt
    data class If(val cond: Expr, val thenBranch: Stmt, val elseBranch: Stmt? = null) : Stmt
    data class While(val cond: Expr, val body: Stmt) : Stmt
    data class DoWhile(val body: Stmt, val cond: Expr) : Stmt
    data class For(val init: Stmt?, val cond: Expr?, val update: Expr?, val body: Stmt) : Stmt
    data class SwitchCase(val value: Expr?, val statements: List<Stmt>) // null value = default
    data class Switch(val expr: Expr, val cases: List<SwitchCase>) : Stmt
    data class Return(val value: Expr?) : Stmt
    data object Break : Stmt
    data object Continue : Stmt
    data object Empty : Stmt
}

data class ParamDecl(val typeName: String, val name: String)

data class FuncDecl(
    val returnType: String,
    val name: String,
    val params: List<ParamDecl>,
    val body: Stmt.Block
)

data class ArduinoProgram(
    val globals: List<Stmt.VarDecl>,
    val functions: Map<String, FuncDecl>
)
