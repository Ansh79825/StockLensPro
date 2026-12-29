"""Safe recursive-descent AST parser & evaluator for StockLens Pro screener queries."""
from __future__ import annotations
import ast
import operator
from dataclasses import dataclass
from typing import Any, Callable, Dict, List, Optional

ALLOWED_FIELDS = {
    "marketcap", "price", "changepct", "pe", "pb", "roe", "roce", "debttoequity",
    "revenuegrowth3y", "profitgrowth3y", "dividendyield", "operatingmargin",
    "rsi14", "sma20", "sma50", "sma200", "relativevolume", "return1m", "return3m",
}

ALLOWED_OPS: Dict[type, Callable[[Any, Any], bool]] = {
    ast.Gt: operator.gt,
    ast.GtE: operator.ge,
    ast.Lt: operator.lt,
    ast.LtE: operator.le,
    ast.Eq: operator.eq,
    ast.NotEq: operator.ne,
}


def _normalize_query(expr: str) -> str:
    # Convert user-friendly DSL keywords into Python-parseable AST syntax safely (never eval'd!)
    import re
    s = expr.strip()
    s = re.sub(r"\b(\d+(?:\.\d+)?)\s*Cr\b", r"\1", s, flags=re.IGNORECASE)
    s = re.sub(r"\bAND\b", "and", s, flags=re.IGNORECASE)
    s = re.sub(r"\bOR\b", "or", s, flags=re.IGNORECASE)
    s = re.sub(r"\bNOT\b", "not", s, flags=re.IGNORECASE)
    s = re.sub(r"(?<![<>=!])=(?!=)", "==", s)
    return s


def validate_expression(expr: str) -> ast.Expression:
    if not expr or not expr.strip():
        raise ValueError("Expression cannot be empty.")
    if len(expr) > 512:
        raise ValueError("Expression too long (max 512 chars).")
    normalized = _normalize_query(expr)
    try:
        tree = ast.parse(normalized, mode="eval")
    except SyntaxError as exc:
        raise ValueError(f"Invalid screener syntax: {exc.msg}") from exc

    for node in ast.walk(tree):
        if isinstance(node, (ast.Call, ast.Attribute, ast.Subscript, ast.Lambda, ast.Import, ast.ImportFrom)):
            raise ValueError("Unsafe syntax detected in screener expression.")
        if isinstance(node, ast.Name) and node.id.lower() not in ALLOWED_FIELDS:
            raise ValueError(f"Unknown metric: {node.id}")
    return tree


def _eval_node(node: ast.AST, ctx: Dict[str, Optional[float]]) -> Any:
    if isinstance(node, ast.Expression):
        return _eval_node(node.body, ctx)
    if isinstance(node, ast.Constant) and isinstance(node.value, (int, float)):
        return float(node.value)
    if isinstance(node, ast.Name):
        return ctx.get(node.id.lower())
    if isinstance(node, ast.UnaryOp) and isinstance(node.op, ast.Not):
        return not bool(_eval_node(node.operand, ctx))
    if isinstance(node, ast.UnaryOp) and isinstance(node.op, ast.USub):
        v = _eval_node(node.operand, ctx)
        return None if v is None else -float(v)
    if isinstance(node, ast.BoolOp):
        if isinstance(node.op, ast.And):
            return all(bool(_eval_node(v, ctx)) for v in node.values)
        if isinstance(node.op, ast.Or):
            return any(bool(_eval_node(v, ctx)) for v in node.values)
        raise ValueError("Unsupported boolean operator.")
    if isinstance(node, ast.Compare):
        left = _eval_node(node.left, ctx)
        for op, comparator in zip(node.ops, node.comparators):
            right = _eval_node(comparator, ctx)
            if left is None or right is None:
                return False
            fn = ALLOWED_OPS.get(type(op))
            if fn is None:
                raise ValueError(f"Unsupported comparison operator: {type(op).__name__}")
            if not fn(float(left), float(right)):
                return False
            left = right
        return True
    raise ValueError(f"Unsupported AST node: {type(node).__name__}")


def run_screener(expr: str, rows: List[Dict[str, Any]]) -> List[Dict[str, Any]]:
    tree = validate_expression(expr)
    out = []
    for row in rows:
        ctx = {k.lower(): v for k, v in row.items() if isinstance(v, (int, float)) or v is None}
        if bool(_eval_node(tree, ctx)):
            out.append(row)
    return out
