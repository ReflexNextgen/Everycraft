package porter.j.java.util.concurrent;

import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;

public interface CompletionStage<T> {
    <U> CompletionStage<U> thenApply(Function<? super T, ? extends U> f);

    <U> CompletionStage<U> thenApplyAsync(Function<? super T, ? extends U> f);

    <U> CompletionStage<U> thenApplyAsync(Function<? super T, ? extends U> f, Executor e);

    CompletionStage<Void> thenAccept(Consumer<? super T> f);

    CompletionStage<Void> thenAcceptAsync(Consumer<? super T> f);

    CompletionStage<Void> thenAcceptAsync(Consumer<? super T> f, Executor e);

    CompletionStage<Void> thenRun(Runnable f);

    CompletionStage<Void> thenRunAsync(Runnable f);

    CompletionStage<Void> thenRunAsync(Runnable f, Executor e);

    <U, V> CompletionStage<V> thenCombine(
            CompletionStage<? extends U> o, BiFunction<? super T, ? super U, ? extends V> f);

    <U> CompletionStage<U> thenCompose(Function<? super T, ? extends CompletionStage<U>> f);

    <U> CompletionStage<U> handle(BiFunction<? super T, Throwable, ? extends U> f);

    CompletionStage<T> whenComplete(BiConsumer<? super T, ? super Throwable> f);

    CompletionStage<T> exceptionally(Function<Throwable, ? extends T> f);

    CompletableFuture<T> toCompletableFuture();
}
