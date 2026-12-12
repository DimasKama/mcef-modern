package net.dimaskama.mcef.impl;

import com.sun.jna.Function;
import com.sun.jna.NativeLibrary;
import com.sun.jna.Pointer;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Waits for futures without deadlocking the macOS main thread.
 * <p>
 * On macOS, Minecraft's render thread is the process main (AppKit) thread.
 * JCEF performs parts of its initialization on that thread via
 * {@code performSelectorOnMainThread:waitUntilDone:YES}, so blocking it with a plain
 * {@link CompletableFuture#join()} while CEF initializes deadlocks the game.
 * Here, the main run loop is kept spinning while waiting instead.
 */
public final class MainThreadAwareWaiter {

    private static final boolean IS_MACOS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("mac");
    private static final double RUN_LOOP_SLICE_SECONDS = 0.01;

    private static volatile MacRunLoop macRunLoop;
    private static volatile boolean macRunLoopFailed;

    private MainThreadAwareWaiter() {
    }

    public static <T> T join(CompletableFuture<T> future) {
        if (IS_MACOS && !future.isDone()) {
            MacRunLoop runLoop = getMacRunLoop();
            if (runLoop != null && runLoop.isMainThread()) {
                while (!future.isDone()) {
                    runLoop.runOnce(RUN_LOOP_SLICE_SECONDS);
                }
            }
        }
        return future.join();
    }

    private static MacRunLoop getMacRunLoop() {
        if (macRunLoop == null && !macRunLoopFailed) {
            synchronized (MainThreadAwareWaiter.class) {
                if (macRunLoop == null && !macRunLoopFailed) {
                    try {
                        macRunLoop = new MacRunLoop();
                    } catch (Throwable e) {
                        macRunLoopFailed = true;
                        MCEFModern.LOGGER.error("Failed to access the macOS main run loop, waiting on the main thread may deadlock", e);
                    }
                }
            }
        }
        return macRunLoop;
    }

    private static final class MacRunLoop {

        private static final int K_CF_RUN_LOOP_RUN_FINISHED = 1;

        private final Function pthreadMainNp;
        private final Function cfRunLoopRunInMode;
        private final Pointer defaultMode;

        private MacRunLoop() {
            NativeLibrary coreFoundation = NativeLibrary.getInstance("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation");
            pthreadMainNp = NativeLibrary.getProcess().getFunction("pthread_main_np");
            cfRunLoopRunInMode = coreFoundation.getFunction("CFRunLoopRunInMode");
            // kCFRunLoopDefaultMode is a global CFStringRef variable
            defaultMode = coreFoundation.getGlobalVariableAddress("kCFRunLoopDefaultMode").getPointer(0);
        }

        boolean isMainThread() {
            return pthreadMainNp.invokeInt(new Object[0]) != 0;
        }

        void runOnce(double seconds) {
            // SInt32 CFRunLoopRunInMode(CFRunLoopMode mode, CFTimeInterval seconds, Boolean returnAfterSourceHandled)
            int result = cfRunLoopRunInMode.invokeInt(new Object[]{defaultMode, seconds, (byte) 1});
            if (result == K_CF_RUN_LOOP_RUN_FINISHED) {
                // No sources in this mode, the call returned immediately: avoid busy spinning
                try {
                    Thread.sleep(1L);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

    }

}
