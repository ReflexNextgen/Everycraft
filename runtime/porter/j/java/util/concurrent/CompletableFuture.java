package porter.j.java.util.concurrent;

import porter.Rt;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public class CompletableFuture<T> implements Future<T>, CompletionStage<T> {
    public interface AsynchronousCompletionTask {}

    private static final Executor NOW = Runnable::run;
    private boolean done;
    private T value;
    private Throwable error;
    private List<Runnable> after;

    private static Executor pool() {
        return ForkJoinPool.commonPool();
    }

    private boolean finish(T v, Throwable e) {
        if (done) return false;
        value = v;
        error = e;
        done = true;
        List<Runnable> l = after;
        after = null;
        Rt.wake(this);
        if (l != null) for (Runnable r : l) r.run();
        return true;
    }

    private static Throwable wrap(Throwable e) {
        return e instanceof CompletionException ? e : new CompletionException(e);
    }

    private void then(Executor e, Runnable r) {
        Runnable go = () -> e.execute(r);
        if (done) go.run();
        else {
            if (after == null) after = new ArrayList<>();
            after.add(go);
        }
    }

    private interface Step<T, U> {
        void run(T v, Throwable e, CompletableFuture<U> out) throws Throwable;
    }

    private <U> CompletableFuture<U> next(Executor e, boolean both, Step<T, U> s) {
        CompletableFuture<U> out = newIncompleteFuture();
        then(
                both || !done || error == null ? e : NOW,
                () -> {
                    if (error != null && !both) {
                        out.finish(null, wrap(error));
                        return;
                    }
                    try {
                        s.run(value, error, out);
                    } catch (Throwable t) {
                        out.finish(null, wrap(t));
                    }
                });
        return out;
    }

    public <U> CompletableFuture<U> newIncompleteFuture() {
        return new CompletableFuture<>();
    }

    public Executor defaultExecutor() {
        return pool();
    }

    public static <U> CompletableFuture<U> supplyAsync(Supplier<U> s) {
        return supplyAsync(s, pool());
    }

    public static <U> CompletableFuture<U> supplyAsync(Supplier<U> s, Executor e) {
        CompletableFuture<U> f = new CompletableFuture<>();
        e.execute(
                () -> {
                    if (f.done) return;
                    try {
                        f.finish(s.get(), null);
                    } catch (Throwable t) {
                        f.finish(null, wrap(t));
                    }
                });
        return f;
    }

    public static CompletableFuture<Void> runAsync(Runnable r) {
        return runAsync(r, pool());
    }

    public static CompletableFuture<Void> runAsync(Runnable r, Executor e) {
        return supplyAsync(
                () -> {
                    r.run();
                    return null;
                },
                e);
    }

    public static <U> CompletableFuture<U> completedFuture(U v) {
        CompletableFuture<U> f = new CompletableFuture<>();
        f.finish(v, null);
        return f;
    }

    public static <U> CompletableFuture<U> failedFuture(Throwable t) {
        CompletableFuture<U> f = new CompletableFuture<>();
        f.finish(null, t);
        return f;
    }

    public static <U> CompletionStage<U> completedStage(U v) {
        return completedFuture(v);
    }

    public static CompletableFuture<Void> allOf(CompletableFuture<?>... all) {
        CompletableFuture<Void> out = new CompletableFuture<>();
        int[] left = {all.length};
        Throwable[] bad = new Throwable[1];
        if (all.length == 0) out.finish(null, null);
        for (CompletableFuture<?> f : all)
            f.then(
                    NOW,
                    () -> {
                        if (f.error != null) bad[0] = wrap(f.error);
                        if (--left[0] == 0) out.finish(null, bad[0]);
                    });
        return out;
    }

    public static CompletableFuture<Object> anyOf(CompletableFuture<?>... all) {
        CompletableFuture<Object> out = new CompletableFuture<>();
        for (CompletableFuture<?> f : all)
            f.then(NOW, () -> out.finish(f.value, f.error == null ? null : wrap(f.error)));
        return out;
    }

    public boolean complete(T v) {
        return finish(v, null);
    }

    public boolean completeExceptionally(Throwable t) {
        if (t == null) throw new NullPointerException();
        return finish(null, t);
    }

    public CompletableFuture<T> completeAsync(Supplier<? extends T> s, Executor e) {
        e.execute(
                () -> {
                    try {
                        finish(s.get(), null);
                    } catch (Throwable t) {
                        finish(null, wrap(t));
                    }
                });
        return this;
    }

    public CompletableFuture<T> completeAsync(Supplier<? extends T> s) {
        return completeAsync(s, pool());
    }

    public void obtrudeValue(T v) {
        done = false;
        finish(v, null);
    }

    public void obtrudeException(Throwable t) {
        done = false;
        finish(null, t);
    }

    public boolean cancel(boolean b) {
        return finish(null, new CancellationException()) || isCancelled();
    }

    public boolean isCancelled() {
        return done && error instanceof CancellationException;
    }

    public boolean isDone() {
        return done;
    }

    public boolean isCompletedExceptionally() {
        return done && error != null;
    }

    private T report() throws ExecutionException {
        if (error == null) return value;
        if (error instanceof CancellationException) throw (CancellationException) error;
        throw new ExecutionException(
                error instanceof CompletionException && error.getCause() != null
                        ? error.getCause()
                        : error);
    }

    private T value() {
        if (error == null) return value;
        if (error instanceof CancellationException) throw (CancellationException) error;
        throw (CompletionException) wrap(error);
    }

    public T get() throws InterruptedException, ExecutionException {
        while (!done) if (!ForkJoinWorkerThread.help()) Rt.await(this);
        return report();
    }

    public T get(long t, TimeUnit u)
            throws InterruptedException, ExecutionException, TimeoutException {
        long end = System.currentTimeMillis() + u.toMillis(t);
        while (!done) {
            long left = end - System.currentTimeMillis();
            if (left <= 0) throw new TimeoutException();
            if (!ForkJoinWorkerThread.help()) Rt.await(this, left);
        }
        return report();
    }

    public T join() {
        while (!done) {
            try {
                if (!ForkJoinWorkerThread.help()) Rt.await(this);
            } catch (InterruptedException e) {
                continue;
            }
        }
        return value();
    }

    public T getNow(T v) {
        return done ? value() : v;
    }

    public T resultNow() {
        if (!done || error != null) throw new IllegalStateException();
        return value;
    }

    public Throwable exceptionNow() {
        if (!done || error == null) throw new IllegalStateException();
        return error;
    }

    public CompletableFuture<T> toCompletableFuture() {
        return this;
    }

    public CompletableFuture<T> copy() {
        return thenApply(x -> x);
    }

    public CompletionStage<T> minimalCompletionStage() {
        return copy();
    }

    public int getNumberOfDependents() {
        return after == null ? 0 : after.size();
    }

    public CompletableFuture<T> orTimeout(long t, TimeUnit u) {
        delay(t, u, () -> finish(null, new TimeoutException()));
        return this;
    }

    public CompletableFuture<T> completeOnTimeout(T v, long t, TimeUnit u) {
        delay(t, u, () -> finish(v, null));
        return this;
    }

    private static void delay(long t, TimeUnit u, Runnable r) {
        Rt.start(
                new Thread(
                        () -> {
                            try {
                                Rt.sleep(u.toMillis(t));
                                r.run();
                            } catch (InterruptedException e) {
                                r.run();
                            }
                        },
                        "CompletableFutureDelayScheduler"));
    }

    public static Executor delayedExecutor(long t, TimeUnit u) {
        return delayedExecutor(t, u, pool());
    }

    public static Executor delayedExecutor(long t, TimeUnit u, Executor e) {
        return r -> delay(t, u, () -> e.execute(r));
    }

    public <U> CompletableFuture<U> thenApply(Function<? super T, ? extends U> f) {
        return thenApplyAsync(f, NOW);
    }

    public <U> CompletableFuture<U> thenApplyAsync(Function<? super T, ? extends U> f) {
        return thenApplyAsync(f, pool());
    }

    public <U> CompletableFuture<U> thenApplyAsync(Function<? super T, ? extends U> f, Executor e) {
        return next(e, false, (v, x, out) -> out.finish(f.apply(v), null));
    }

    public CompletableFuture<Void> thenAccept(Consumer<? super T> f) {
        return thenAcceptAsync(f, NOW);
    }

    public CompletableFuture<Void> thenAcceptAsync(Consumer<? super T> f) {
        return thenAcceptAsync(f, pool());
    }

    public CompletableFuture<Void> thenAcceptAsync(Consumer<? super T> f, Executor e) {
        return next(
                e,
                false,
                (v, x, out) -> {
                    f.accept(v);
                    out.finish(null, null);
                });
    }

    public CompletableFuture<Void> thenRun(Runnable f) {
        return thenRunAsync(f, NOW);
    }

    public CompletableFuture<Void> thenRunAsync(Runnable f) {
        return thenRunAsync(f, pool());
    }

    public CompletableFuture<Void> thenRunAsync(Runnable f, Executor e) {
        return next(
                e,
                false,
                (v, x, out) -> {
                    f.run();
                    out.finish(null, null);
                });
    }

    public <U> CompletableFuture<U> thenCompose(
            Function<? super T, ? extends CompletionStage<U>> f) {
        return thenComposeAsync(f, NOW);
    }

    public <U> CompletableFuture<U> thenComposeAsync(
            Function<? super T, ? extends CompletionStage<U>> f) {
        return thenComposeAsync(f, pool());
    }

    public <U> CompletableFuture<U> thenComposeAsync(
            Function<? super T, ? extends CompletionStage<U>> f, Executor e) {
        return next(
                e,
                false,
                (v, x, out) -> {
                    CompletableFuture<U> n = f.apply(v).toCompletableFuture();
                    n.then(NOW, () -> out.finish(n.value, n.error == null ? null : wrap(n.error)));
                });
    }

    public <U, V> CompletableFuture<V> thenCombine(
            CompletionStage<? extends U> o, BiFunction<? super T, ? super U, ? extends V> f) {
        return thenCombineAsync(o, f, NOW);
    }

    public <U, V> CompletableFuture<V> thenCombineAsync(
            CompletionStage<? extends U> o, BiFunction<? super T, ? super U, ? extends V> f) {
        return thenCombineAsync(o, f, pool());
    }

    public <U, V> CompletableFuture<V> thenCombineAsync(
            CompletionStage<? extends U> o,
            BiFunction<? super T, ? super U, ? extends V> f,
            Executor e) {
        CompletableFuture<? extends U> b = o.toCompletableFuture();
        return allOf(this, b)
                .next(e, false, (v, x, out) -> out.finish(f.apply(value, b.value), null));
    }

    public <U> CompletableFuture<Void> thenAcceptBoth(
            CompletionStage<? extends U> o, BiConsumer<? super T, ? super U> f) {
        return thenAcceptBothAsync(o, f, NOW);
    }

    public <U> CompletableFuture<Void> thenAcceptBothAsync(
            CompletionStage<? extends U> o, BiConsumer<? super T, ? super U> f) {
        return thenAcceptBothAsync(o, f, pool());
    }

    public <U> CompletableFuture<Void> thenAcceptBothAsync(
            CompletionStage<? extends U> o, BiConsumer<? super T, ? super U> f, Executor e) {
        return thenCombineAsync(
                o,
                (a, b) -> {
                    f.accept(a, b);
                    return null;
                },
                e);
    }

    public CompletableFuture<Void> runAfterBoth(CompletionStage<?> o, Runnable r) {
        return allOf(this, o.toCompletableFuture()).thenRun(r);
    }

    private CompletableFuture<T> either(CompletionStage<? extends T> o) {
        CompletableFuture<T> out = new CompletableFuture<>();
        CompletableFuture<? extends T> b = o.toCompletableFuture();
        then(NOW, () -> out.finish(value, error));
        b.then(NOW, () -> out.finish(b.value, b.error));
        return out;
    }

    public <U> CompletableFuture<U> applyToEither(
            CompletionStage<? extends T> o, Function<? super T, U> f) {
        return either(o).thenApply(f);
    }

    public <U> CompletableFuture<U> applyToEitherAsync(
            CompletionStage<? extends T> o, Function<? super T, U> f, Executor e) {
        return either(o).thenApplyAsync(f, e);
    }

    public CompletableFuture<Void> acceptEither(
            CompletionStage<? extends T> o, Consumer<? super T> f) {
        return either(o).thenAccept(f);
    }

    public CompletableFuture<Void> runAfterEither(CompletionStage<?> o, Runnable r) {
        CompletableFuture<?> b = o.toCompletableFuture();
        return anyOf(this, b).thenRun(r);
    }

    public <U> CompletableFuture<U> handle(BiFunction<? super T, Throwable, ? extends U> f) {
        return handleAsync(f, NOW);
    }

    public <U> CompletableFuture<U> handleAsync(BiFunction<? super T, Throwable, ? extends U> f) {
        return handleAsync(f, pool());
    }

    public <U> CompletableFuture<U> handleAsync(
            BiFunction<? super T, Throwable, ? extends U> f, Executor e) {
        return next(e, true, (v, x, out) -> out.finish(f.apply(v, x), null));
    }

    public CompletableFuture<T> whenComplete(BiConsumer<? super T, ? super Throwable> f) {
        return whenCompleteAsync(f, NOW);
    }

    public CompletableFuture<T> whenCompleteAsync(BiConsumer<? super T, ? super Throwable> f) {
        return whenCompleteAsync(f, pool());
    }

    public CompletableFuture<T> whenCompleteAsync(
            BiConsumer<? super T, ? super Throwable> f, Executor e) {
        return next(
                e,
                true,
                (v, x, out) -> {
                    Throwable bad = x;
                    try {
                        f.accept(v, x);
                    } catch (Throwable t) {
                        if (bad == null) bad = t;
                    }
                    out.finish(v, bad == null ? null : wrap(bad));
                });
    }

    public CompletableFuture<T> exceptionally(Function<Throwable, ? extends T> f) {
        return exceptionallyAsync(f, NOW);
    }

    public CompletableFuture<T> exceptionallyAsync(Function<Throwable, ? extends T> f) {
        return exceptionallyAsync(f, pool());
    }

    public CompletableFuture<T> exceptionallyAsync(Function<Throwable, ? extends T> f, Executor e) {
        return next(e, true, (v, x, out) -> out.finish(x == null ? v : f.apply(x), null));
    }

    public CompletableFuture<T> exceptionallyCompose(
            Function<Throwable, ? extends CompletionStage<T>> f) {
        return exceptionallyComposeAsync(f, NOW);
    }

    public CompletableFuture<T> exceptionallyComposeAsync(
            Function<Throwable, ? extends CompletionStage<T>> f, Executor e) {
        return next(
                e,
                true,
                (v, x, out) -> {
                    if (x == null) {
                        out.finish(v, null);
                        return;
                    }
                    CompletableFuture<T> n = f.apply(x).toCompletableFuture();
                    n.then(NOW, () -> out.finish(n.value, n.error == null ? null : wrap(n.error)));
                });
    }

    public String toString() {
        return super.toString()
                + (done
                        ? error == null
                                ? "[Completed normally]"
                                : "[Completed exceptionally: " + error + "]"
                        : "[Not completed]");
    }
}
