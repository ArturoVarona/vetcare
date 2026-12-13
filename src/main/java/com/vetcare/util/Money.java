package com.vetcare.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Formato de dinero: siempre dos decimales, con punto. */
public final class Money {

    private static final int DECIMALS = 2;

    private Money() { }

    /** "12.50", sin símbolo; sirve para reportes. Un valor null cuenta como cero. */
    public static String plain(BigDecimal amount) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        return value.setScale(DECIMALS, RoundingMode.HALF_UP).toPlainString();
    }
}
