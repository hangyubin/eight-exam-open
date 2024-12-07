package com.eight.common.utils.enumeration;

public interface Enumerable<V> {
    V value();

    static <E extends Enum<E>, K> E findByValue(Class<E> enumCls, K value) {
        return com.eight.common.utils.enumeration.EnumFinder.findByValue(enumCls, value);
    }
}
