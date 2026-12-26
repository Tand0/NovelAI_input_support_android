package com.github.tand0.naiview.memo;

import com.github.tand0.naiview.R;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.text.Normalizer;

/**
 * 電卓の計算部分 (Android に依存しない)
 * <p>SHARP EL-G37 の取扱説明書の動作に合わせている (TABスイッチ=F, GTスイッチ=GT の状態に相当)。
 * 12桁で計算し、あふれた小数部は切り捨てる。</p>
 */
public class CalculatorEngine {

    /** キーの種類。レイアウトの android:tag にこの名前を書く */
    public enum Key {
        D0, D1, D2, D3, D4, D5, D6, D7, D8, D9, D00, DOT,
        ADD, SUB, MUL, DIV, EQUAL, PERCENT,
        CE, C, CA, M_PLUS, M_MINUS, RM, CM, GT, SHIFT, SQRT, SIGN
    }

    /** 計算できる桁数 */
    static final int MAX_DIGITS = 12;

    /** 整数部がこの値以上になったらエラー */
    private static final BigDecimal LIMIT = BigDecimal.TEN.pow(MAX_DIGITS);

    /** % の計算に使う 100 */
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /** 割り算と平方根の途中計算の精度 */
    private static final MathContext CONTEXT = new MathContext(40, RoundingMode.DOWN);

    /** 計算できないとき (0での除算、桁あふれ、負数の平方根) の例外 */
    private static class CalculateException extends RuntimeException {
    }

    /** 入力中の文字列 (入力中でなければ null) */
    private String entry = null;
    /** 表示中の値 (入力中でないとき) */
    private BigDecimal display = BigDecimal.ZERO;
    /** 演算子の左側の値 */
    private BigDecimal left = BigDecimal.ZERO;
    /** = を押した後に表示する式 (例: 1+1=) */
    private String finishedText = "";
    /** 演算子の左側の式 (表示用) */
    private String leftText = "";
    /** leftText が 200+10% のような式か。× や ÷ が続くときに、かっこを付けるため */
    private boolean leftIsSum = false;
    /** % を押した直後に表示する式 (それ以外は null) */
    private String percentText = null;
    /** percentText が足し算か引き算か */
    private boolean percentIsSum = false;
    /** 押された演算子 (ADD, SUB, MUL, DIV か null) */
    private Key operator = null;
    /** 演算子の右側の値が入力されたか */
    private boolean rightReady = false;
    /** 定数計算の演算子 (= を続けて押したとき用) */
    private Key constantOperator = null;
    /** 定数計算の値 */
    private BigDecimal constant = BigDecimal.ZERO;
    /** 「200 × 10 %」の 200。直後に + か - が押されたら割増・割引計算にする */
    private BigDecimal percentBase = null;
    /** 割増・割引計算の元の値 */
    private BigDecimal markupBase = null;
    /** メモリー */
    private BigDecimal memory = BigDecimal.ZERO;
    /** GT(累計)メモリー */
    private BigDecimal grandTotal = BigDecimal.ZERO;
    /** 直前に押したキー */
    private Key lastKey = null;
    /** エラー中か */
    private boolean error = false;

    /**
     * キーを押す
     * @param key キー
     */
    public void press(Key key) {
        if (error && key != Key.C && key != Key.CA) {
            return; // エラー中は C か CA しか受け付けない
        }
        BigDecimal base = percentBase;
        percentBase = null;
        String percent = percentText;
        percentText = null;
        finishedText = "";
        try {
            switch (key) {
                case ADD:
                case SUB:
                case MUL:
                case DIV:
                    pressOperator(key, base, percent);
                    break;
                case EQUAL:
                    if (percent != null) {
                        finishedText = percent + "="; // % を押したときに計算済み
                        break;
                    }
                    setResult(calculate());
                    grandTotal = fit(grandTotal.add(display));
                    break;
                case PERCENT:
                    pressPercent();
                    break;
                case M_PLUS:
                    pressMemory(false);
                    break;
                case M_MINUS:
                    pressMemory(true);
                    break;
                case RM:
                    recall(memory);
                    break;
                case CM:
                    memory = BigDecimal.ZERO;
                    break;
                case GT:
                    if (lastKey == Key.GT) {
                        grandTotal = BigDecimal.ZERO; // 2回続けて押したらクリア
                    } else {
                        recall(grandTotal);
                    }
                    break;
                case SQRT:
                    if (value().signum() < 0) {
                        throw new CalculateException();
                    }
                    recall(fit(value().sqrt(CONTEXT)));
                    break;
                case SIGN:
                    pressSign();
                    break;
                case SHIFT:
                    pressShift();
                    break;
                case CE:
                    if (!isWaitingRight()) {
                        entry = "0";
                    }
                    break;
                case C:
                    clear();
                    break;
                case CA:
                    clear();
                    memory = BigDecimal.ZERO;
                    grandTotal = BigDecimal.ZERO;
                    break;
                case D00:
                    pressDigit('0');
                    pressDigit('0');
                    break;
                case DOT:
                    pressDot();
                    break;
                default:
                    pressDigit((char) ('0' + key.ordinal() - Key.D0.ordinal()));
                    break;
            }
        } catch (CalculateException e) {
            clear();
            error = true;
        }
        // GT を2回押してクリアした後の GT は、また1回目として数える
        lastKey = (key == Key.GT && lastKey == Key.GT) ? null : key;
    }

    /**
     * 文字列の数値を、入力した値として取り込む (RM と同じ扱い)
     * <p>カンマ、空白、全角の数字やマイナスは許す。小数部は12桁に収まるように切り捨てる。</p>
     * @param text 取り込む文字列
     * @return 取り込めたら true。エラー中、数値でない、桁あふれのときは false
     */
    public boolean paste(String text) {
        if (error) {
            return false;
        }
        BigDecimal value = parse(text);
        if (value == null) {
            return false;
        }
        percentBase = null;
        percentText = null;
        finishedText = "";
        recall(value);
        lastKey = null;
        return true;
    }

    /**
     * 文字列を12桁に収めた数値にする
     * @param text 文字列 (null 可)
     * @return 数値。数値でないか、整数部が12桁を超えるときは null
     */
    static BigDecimal parse(String text) {
        if (text == null) {
            return null;
        }
        String s = Normalizer.normalize(text, Normalizer.Form.NFKC)
                .replaceAll("[\\s,]", "")
                .replace('−', '-');
        if (!s.matches("-?(\\d+\\.?\\d*|\\.\\d+)")) {
            return null;
        }
        try {
            return fit(new BigDecimal(s));
        } catch (CalculateException e) {
            return null;
        }
    }

    /**
     * クリップボードにコピーする値 (カンマなし)
     * @return 表示している値
     */
    public String getValueText() {
        return value().toPlainString();
    }

    /** 演算子が押された直後で、右側の値を待っているか */
    private boolean isWaitingRight() {
        return operator != null && !rightReady;
    }

    /** 表示している値 */
    private BigDecimal value() {
        return (entry == null) ? display : new BigDecimal(entry);
    }

    /** メモリー以外をクリアする */
    private void clear() {
        entry = null;
        display = BigDecimal.ZERO;
        left = BigDecimal.ZERO;
        operator = null;
        rightReady = false;
        constantOperator = null;
        constant = BigDecimal.ZERO;
        percentBase = null;
        markupBase = null;
        percentText = null;
        finishedText = "";
        error = false;
    }

    /** 値を呼び出して、入力した値と同じ扱いにする */
    private void recall(BigDecimal newValue) {
        entry = null;
        display = newValue;
        rightReady = true;
    }

    /** 計算結果を表示して、計算を終える */
    private void setResult(BigDecimal result) {
        BigDecimal fitted = fit(result);
        entry = null;
        display = fitted;
        operator = null;
        rightReady = false;
        markupBase = null;
    }

    private void pressDigit(char digit) {
        if (entry == null) {
            entry = "0";
        }
        rightReady = true;
        if (entry.equals("0") || entry.equals("-0")) {
            entry = entry.substring(0, entry.length() - 1) + digit;
        } else if (entry.replaceAll("[^0-9]", "").length() < MAX_DIGITS) {
            entry = entry + digit;
        }
    }

    private void pressDot() {
        if (entry == null) {
            entry = "0";
        }
        rightReady = true;
        if (!entry.contains(".")) {
            entry = entry + ".";
        }
    }

    private void pressSign() {
        if (entry == null) {
            recall(display.negate());
        } else {
            entry = entry.startsWith("-") ? entry.substring(1) : "-" + entry;
        }
    }

    /** 1桁削る */
    private void pressShift() {
        if (isWaitingRight()) {
            return;
        }
        String text = (entry == null) ? display.toPlainString() : entry;
        text = text.substring(0, text.length() - 1);
        entry = (text.isEmpty() || text.equals("-") || text.equals("-0")) ? "0" : text;
    }

    private void pressOperator(Key key, BigDecimal base, String percent) {
        if (operator == null) {
            leftText = (percent != null) ? percent : getDisplayText();
            leftIsSum = percent != null && percentIsSum;
            left = value();
        } else if (rightReady) {
            // 続けて計算するときは、ここまでの結果を左側の値にする
            left = fit(apply(operator, left, value()));
            leftText = format(left.toPlainString());
            leftIsSum = false;
        } // それ以外は演算子の押し間違いの訂正
        entry = null;
        display = left;
        operator = key;
        rightReady = false;
        markupBase = (key == Key.ADD || key == Key.SUB) ? base : null;
    }

    /** = の計算をする */
    private BigDecimal calculate() {
        BigDecimal now = value();
        if (operator == null) {
            // 定数計算 (例: 34 + 57 = の後の 45 = は 45 + 57)
            if (constantOperator == null) {
                finishedText = getDisplayText() + "=";
                return now;
            }
            boolean multiply = constantOperator == Key.MUL; // 掛け算は左側の値が定数
            finishedText = toExpression(multiply ? constant : now, constantOperator,
                    multiply ? now : constant);
            return apply(constantOperator, now, constant);
        }
        constantOperator = operator;
        if (rightReady) {
            // 掛け算だけは、左側の値が定数になる
            constant = (operator == Key.MUL) ? left : now;
            finishedText = getExpressionText() + withParentheses(getDisplayText()) + "=";
            return apply(operator, left, now);
        }
        constant = left;
        finishedText = getExpressionText() + "=";
        if (markupBase != null) {
            return apply(operator, markupBase, left); // 割増・割引計算 200 × 10 % + =
        } else if (operator == Key.MUL) {
            finishedText = toExpression(left, operator, left);
            return apply(Key.MUL, left, left); // べき計算 4 × =
        } else if (operator == Key.DIV) {
            finishedText = toExpression(BigDecimal.ONE, operator, left);
            return apply(Key.DIV, BigDecimal.ONE, left); // 逆数計算 5 ÷ =
        }
        return left;
    }

    private void pressPercent() {
        BigDecimal now = value();
        Key key = operator;
        BigDecimal base = left;
        BigDecimal rate = now;
        String text = getDisplayText() + "%";
        if (key != null) {
            text = getExpressionText() + withParentheses(getDisplayText()) + "%";
            constantOperator = key;
            constant = (key == Key.MUL) ? left : now;
        } else if (constantOperator == null) {
            setResult(now.divide(HUNDRED, CONTEXT)); // 演算子が無いときは単に 1/100
            percentText = text;
            percentIsSum = false;
            return;
        } else {
            key = constantOperator;
            base = (key == Key.MUL) ? constant : now;
            rate = (key == Key.MUL) ? now : constant;
            text = toExpression(base, key, rate).replace('=', '%');
        }
        BigDecimal result;
        if (key == Key.MUL) {
            result = base.multiply(rate).divide(HUNDRED, CONTEXT);
        } else if (key == Key.DIV) {
            result = apply(Key.DIV, base.multiply(HUNDRED), rate);
        } else {
            result = apply(key, base, base.multiply(rate).divide(HUNDRED, CONTEXT));
        }
        setResult(result);
        percentBase = (key == Key.MUL) ? base : null;
        grandTotal = fit(grandTotal.add(display));
        percentText = text;
        percentIsSum = isSum(key);
    }

    /** M+ と M- は = の働きも兼ねる */
    private void pressMemory(boolean minus) {
        setResult((operator == null) ? value() : calculate());
        memory = fit(minus ? memory.subtract(display) : memory.add(display));
    }

    private static BigDecimal apply(Key key, BigDecimal a, BigDecimal b) {
        switch (key) {
            case ADD:
                return a.add(b);
            case SUB:
                return a.subtract(b);
            case MUL:
                return a.multiply(b);
            default:
                if (b.signum() == 0) {
                    throw new CalculateException();
                }
                return a.divide(b, CONTEXT);
        }
    }

    /** 12桁に収める (小数部は切り捨て、整数部があふれたらエラー) */
    private static BigDecimal fit(BigDecimal source) {
        if (source.abs().compareTo(LIMIT) >= 0) {
            throw new CalculateException();
        }
        int integerDigits = Math.max(1, source.precision() - source.scale());
        int scale = MAX_DIGITS - integerDigits;
        BigDecimal result = source;
        if (scale < source.scale()) {
            result = source.setScale(scale, RoundingMode.DOWN);
        }
        return (result.signum() == 0) ? BigDecimal.ZERO : result.stripTrailingZeros();
    }

    private static boolean isSum(Key key) {
        return key == Key.ADD || key == Key.SUB;
    }

    /**
     * 演算子の記号
     * @param key ADD, SUB, MUL, DIV のどれか
     * @return 記号
     */
    public static String getSymbol(Key key) {
        switch (key) {
            case ADD:
                return "+";
            case SUB:
                return "−";
            case MUL:
                return "×";
            default:
                return "÷";
        }
    }

    /**
     * 上の小さい欄に表示する式
     * <p>計算の途中は 1+ 、= を押した後は 1+1= のようになる (Windows の電卓と同じ)</p>
     * @return 式 (無ければ空文字)
     */
    public String getExpressionText() {
        if (percentText != null) {
            return percentText;
        }
        if (operator == null) {
            return finishedText;
        }
        String text = (leftIsSum && !isSum(operator)) ? "(" + leftText + ")" : leftText;
        return text + getSymbol(operator);
    }

    /** 1+1= のような式を作る */
    private static String toExpression(BigDecimal a, Key key, BigDecimal b) {
        return format(a.toPlainString()) + getSymbol(key)
                + withParentheses(format(b.toPlainString())) + "=";
    }

    /** 演算子の右側に置く数字。負の数には、かっこを付ける */
    private static String withParentheses(String text) {
        return text.startsWith("-") ? "(" + text + ")" : text;
    }

    /**
     * 下の大きい欄に表示する、今の数字か計算結果
     * @return 数字
     */
    public String getDisplayText() {
        return format((entry == null) ? display.toPlainString() : entry);
    }

    /** 3桁ごとにカンマを入れる */
    private static String format(String text) {
        String sign = "";
        if (text.startsWith("-")) {
            sign = "-";
            text = text.substring(1);
        }
        int dot = text.indexOf('.');
        String integer = (dot < 0) ? text : text.substring(0, dot);
        String decimal = (dot < 0) ? "" : text.substring(dot);
        return sign + integer.replaceAll("(?<=\\d)(?=(\\d{3})+$)", ",") + decimal;
    }

    /** @return エラー中なら true */
    public boolean isError() {
        return error;
    }

    /** @return メモリーに 0 以外が入っていれば true */
    public boolean hasMemory() {
        return memory.signum() != 0;
    }

    /** @return GTメモリーに 0 以外が入っていれば true */
    public boolean hasGrandTotal() {
        return grandTotal.signum() != 0;
    }
}
