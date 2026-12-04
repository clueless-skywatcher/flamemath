package io.flamemath.lang.parser;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.flamemath.eval.FlameVironment;
import io.flamemath.expr.BooleanAtom;
import io.flamemath.expr.Compound;
import io.flamemath.expr.DictEntryExpr;
import io.flamemath.expr.DictExpr;
import io.flamemath.expr.Expr;
import io.flamemath.expr.Flambda;
import io.flamemath.expr.IntegerAtom;
import io.flamemath.expr.ListExpr;
import io.flamemath.expr.NullExpr;
import io.flamemath.expr.RealAtom;
import io.flamemath.expr.StringAtom;
import io.flamemath.expr.Symbol;
import io.flamemath.expr.VariadicArgument;
import java.math.BigInteger;
import io.flamemath.lang.FMToken;
import io.flamemath.lang.FMTokenType;
import io.flamemath.lang.lexer.FMLexer;

public class FlameParser {
    private final List<FMToken> tokens;
    private int pos = 0;

    private static final Map<FMTokenType, Integer> PRECEDENCE = Map.ofEntries(
        // Semicolon (compound expression)
        Map.entry(FMTokenType.SEMICOLON, 1),

        // Assignment
        Map.entry(FMTokenType.EQUAL, 2),

        // Dictionary entry
        Map.entry(FMTokenType.COLON, 3),

        // Logical OR
        Map.entry(FMTokenType.PIPE_PIPE, 5),

        // Logical AND
        Map.entry(FMTokenType.AMP_AMP, 6),

        // Equality
        Map.entry(FMTokenType.EQUAL_EQUAL, 7),
        Map.entry(FMTokenType.BANG_EQUAL, 7),

        // Comparison
        Map.entry(FMTokenType.LESS, 8),
        Map.entry(FMTokenType.LESS_EQUAL, 8),
        Map.entry(FMTokenType.GREATER, 8),
        Map.entry(FMTokenType.GREATER_EQUAL, 8),

        // Addition / subtraction
        Map.entry(FMTokenType.PLUS, 9),
        Map.entry(FMTokenType.MINUS, 9),

        // Multiplication / division
        Map.entry(FMTokenType.STAR, 10),
        Map.entry(FMTokenType.SLASH, 10),

        // Exponentiation (right-associative)
        Map.entry(FMTokenType.CARET, 11),

        // Indexing — high so expr[i] binds tightly
        Map.entry(FMTokenType.LBRACKET, 12),
        Map.entry(FMTokenType.LPAREN, 12)
    );

    // Right-associative operators use (prec - 1) for the recursive call
    private static final Set<FMTokenType> RIGHT_ASSOC = Set.of(
        FMTokenType.CARET,
        FMTokenType.EQUAL
    );

    // Maps operator tokens to their Compound head names
    private static final Map<FMTokenType, String> HEAD = Map.ofEntries(
        Map.entry(FMTokenType.PLUS, "Add"),
        Map.entry(FMTokenType.MINUS, "Add"),       // a - b → Add(a, Mul(-1, b))
        Map.entry(FMTokenType.STAR, "Mul"),
        Map.entry(FMTokenType.SLASH, "Mul"),       // a / b → Mul(a, Pow(b, -1))
        Map.entry(FMTokenType.CARET, "Pow"),

        Map.entry(FMTokenType.EQUAL_EQUAL, "Eq"),
        Map.entry(FMTokenType.BANG_EQUAL, "NotEq"),
        Map.entry(FMTokenType.LESS, "Less"),
        Map.entry(FMTokenType.LESS_EQUAL, "LessEq"),
        Map.entry(FMTokenType.GREATER, "Greater"),
        Map.entry(FMTokenType.GREATER_EQUAL, "GreaterEq"),

        Map.entry(FMTokenType.AMP_AMP, "And"),
        Map.entry(FMTokenType.PIPE_PIPE, "Or"),

        Map.entry(FMTokenType.EQUAL, "Set"),
        Map.entry(FMTokenType.SEMICOLON, "Seq"),

        Map.entry(FMTokenType.LBRACKET, "At")
    );

    private int precedenceOf(FMToken token) {
        return PRECEDENCE.getOrDefault(token.type(), 0);
    }

    public FlameParser(String code) throws Exception {
        this.tokens = new FMLexer(code).lex();
    }

    public FMToken peek() {
        if (pos < tokens.size()) {
            return tokens.get(pos);
        }
        return tokens.getLast();
    }

    public FMToken advance() {
        if (pos < tokens.size()) {
            FMToken token = tokens.get(pos);
            pos++;
            return token;
        } else {
            return new FMToken(FMTokenType.EOF, "", pos, pos);
        }
    }

    public FMToken expect(FMTokenType type) throws Exception {
        FMToken peek = peek();
        if (peek.type() != type) {
            throw new Exception(String.format("Expected %s but got %s", type, peek));
        }
        return advance();
    }

    public Expr parse() throws Exception {
        return parseExpr(0);
    }

    public Expr parseAll() throws Exception {
        Expr first = parseExpr(0);
        if (peek().type() == FMTokenType.EOF) {
            return first;
        }
        List<Expr> exprs = new ArrayList<>();
        exprs.add(first);
        while (peek().type() != FMTokenType.EOF) {
            exprs.add(parseExpr(0));
        }
        return new Compound("Seq", exprs);
    }

    private Expr parseExpr(int minPrecedence) throws Exception {
        Expr left = parsePrefix();

        while (precedenceOf(peek()) > minPrecedence) {
            left = parseInfix(left);
        }

        return left;
    }

    private Expr parseInfix(Expr left) throws Exception {
        FMToken operator = advance();
        if (operator.type() == FMTokenType.MINUS) {
            Expr right = parseExpr(precedenceOf(operator));
            return new Compound(
                "Add",
                List.of(
                    left,
                    new Compound("Mul", 
                        List.of(
                            IntegerAtom.MINUS_ONE,
                            right
                        )
                    )
                )
            );
        } else if (operator.type() == FMTokenType.SLASH) {
            Expr right = parseExpr(precedenceOf(operator));
            return new Compound(
                "Mul",
                List.of(
                    left,
                    new Compound("Pow", 
                        List.of(
                            right,
                            IntegerAtom.MINUS_ONE
                        )
                    )
                )
            );
        } else if (operator.type() == FMTokenType.LBRACKET) {
            Expr index = parseExpr(0);
            expect(FMTokenType.RBRACKET);
            return new Compound(
                "At", List.of(left, index)
            );
        } else if (operator.type() == FMTokenType.COLON) {
            Expr value = parseExpr(precedenceOf(operator));
            return new DictEntryExpr(left, value);
        } else if (operator.type() == FMTokenType.LPAREN) {
            List<Expr> args = parseCommaSeparated(FMTokenType.RPAREN);
            expect(FMTokenType.RPAREN);
            return new Compound("Apply", List.of(left, new ListExpr(args)));
        }
        
        int precedence = precedenceOf(operator);
        if (RIGHT_ASSOC.contains(operator.type())) {
            precedence = precedence - 1;
        }
        Expr right = parseExpr(precedence);

        // a[x] = y  →  SetAt(a, x, y)
        if (operator.type() == FMTokenType.EQUAL
                && left instanceof Compound c
                && c.head().equals("At")
                && c.children().size() == 2) {
            return new Compound("SetAt", List.of(c.children().get(0), c.children().get(1), right));
        }

        return new Compound(HEAD.get(operator.type()), List.of(left, right));
    }

    private Expr parsePrefix() throws Exception {
        FMToken token = advance();
        return switch (token.type()) {
            case IDENT -> {
                String name = token.value();
                if (peek().type() == FMTokenType.LPAREN) {
                    advance();
                    List<Expr> args = parseCommaSeparated(FMTokenType.RPAREN);
                    expect(FMTokenType.RPAREN);
                    yield new Compound(name, args);
                } else if (name.equals("True")) {
                    yield BooleanAtom.TRUE;
                } else if (name.equals("False")) {
                    yield BooleanAtom.FALSE;
                } else if (name.equals("Null")) {
                    yield NullExpr.INSTANCE;
                } else {
                    yield new Symbol(name);
                }
            }
            case INTEGER -> new IntegerAtom(new BigInteger(token.value()));
            case REAL -> new RealAtom(Double.parseDouble(token.value()));
            case STRING -> new StringAtom(token.value());
            case LPAREN -> {
                List<Expr> params = parseCommaSeparated(FMTokenType.RPAREN);
                expect(FMTokenType.RPAREN);

                if (peek().type() == FMTokenType.FAT_ARROW) {
                    List<Symbol> symbols = new ArrayList<>();
                    boolean variadic = false;
                    for (int i = 0; i < params.size(); i++) {
                        Expr p = params.get(i);
                        if (p.isHead("Symbol")) {
                            symbols.add((Symbol) p);
                        } else if (p instanceof VariadicArgument va) {
                            if (i != params.size() - 1) {
                                throw new Exception("Variadic parameter must be last");
                            }
                            symbols.add(va.symbol());
                            variadic = true;
                        } else {
                            throw new Exception("Lambda parameters contain only Symbols");
                        }
                    }
                    expect(FMTokenType.FAT_ARROW);
                    Expr body = parseExpr(1);
                    yield new Flambda(symbols, body, new FlameVironment(), variadic);
                } 
                else if (params.size() == 1) {
                    yield params.get(0);
                } else if (params.size() > 1) {
                    throw new Exception("Parsing error: Multiple expressions in parenthesis");
                } else {
                    throw new Exception("Parsing error: Unexpected bare empty parentheses");
                }
            }
            case LBRACKET -> {
                List<Expr> items = parseCommaSeparated(FMTokenType.RBRACKET);
                expect(FMTokenType.RBRACKET);
                yield new ListExpr(items);
            }
            case MINUS -> {
                Expr operand = parseExpr(10); // bind tighter than +/- but looser than ^
                yield new Compound("Mul", List.of(IntegerAtom.MINUS_ONE, operand));
            }
            case BANG -> {
                Expr operand = parseExpr(10);
                yield new Compound("Not", List.of(operand));
            }
            case TRIPLE_DOT -> {
                Expr operand = parseExpr(10);
                if (!(operand instanceof Symbol s)) {
                    throw new Exception("Variadic parameter must be a symbol");
                }
                yield new VariadicArgument(s);
            }
            case LBRACE -> {
                if (peek().type() == FMTokenType.RBRACE) {
                    advance();
                    yield new DictExpr();
                }
                Expr first = parseExpr(0);
                if (first instanceof DictEntryExpr firstEntry) {
                    List<DictEntryExpr> entries = new ArrayList<>();
                    entries.add(firstEntry);
                    while (peek().type() == FMTokenType.COMMA) {
                        advance();
                        Expr e = parseExpr(0);
                        if (!(e instanceof DictEntryExpr)) {
                            throw new Exception("Expected dictionary entry");
                        }
                        entries.add((DictEntryExpr) e);
                    }
                    expect(FMTokenType.RBRACE);
                    Map<Expr, Expr> dict = new HashMap<>();
                    for (var entry: entries) {
                        entry.key().hash();
                        dict.put(entry.key(), entry.value());
                    }
                    yield new DictExpr(dict);
                } else {
                    expect(FMTokenType.RBRACE);
                    yield first;
                }
            }
            default -> throw new Exception("Unexpected token in prefix position: " + token);
        };
    }

    private List<Expr> parseCommaSeparated(FMTokenType closer) throws Exception {
        if (peek().type() == closer) {
            return new ArrayList<>();
        }

        List<Expr> items = new ArrayList<>();
        items.add(parseExpr(0));

        while (peek().type() == FMTokenType.COMMA) {
            advance();
            items.add(parseExpr(0));
            if (peek().type() == closer) {
                break;
            }
        }

        return items;
    }
}
