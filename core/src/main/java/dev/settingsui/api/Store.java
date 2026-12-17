package dev.settingsui.api;

import dev.settingsui.internal.page.History;

import java.util.function.UnaryOperator;

public interface Store<S> extends Value<S> {
    static <S> Store<S> of(Settings<S> settings) {
        return new History<>(settings);
    }

    @Override
    void edit(UnaryOperator<S> change);
}
