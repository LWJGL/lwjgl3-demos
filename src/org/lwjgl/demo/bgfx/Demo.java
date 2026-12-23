/*
 * Copyright LWJGL. All rights reserved.
 * License terms: https://www.lwjgl.org/license
 */
package org.lwjgl.demo.bgfx;

import org.lwjgl.bgfx.*;
import org.lwjgl.glfw.*;
import org.lwjgl.system.*;
import org.lwjgl.system.ffm.FFMPointer;

import java.io.IOException;
import java.lang.foreign.Linker;
import java.lang.invoke.MethodHandles;
import java.nio.ByteBuffer;

import static org.lwjgl.bgfx.BGFX.*;
import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.system.APIUtil.apiLog;
import static org.lwjgl.system.MemoryUtil.*;
import static org.lwjgl.system.ffm.FFM.*;

/**
 * Abstract base class for all bgfx examples.
 */
abstract class Demo {

    private String title;

    protected int renderer = BGFX_RENDERER_TYPE_COUNT;
    private short pciId = BGFX_PCI_ID_NONE;
    private int width = 1280;
    private int height = 720;
    private int debug = BGFX_DEBUG_TEXT;
    private int reset = BGFX_RESET_VSYNC;

    private boolean useCallbacks;
    private boolean useCustomAllocator;

    protected Demo(String title) {
        this.title = title;
    }

    protected abstract void create() throws IOException;

    protected abstract void frame(float time, float frameTime);

    protected abstract void dispose();

    protected void run(String[] args) {

        parseArgs(args);

        try (MemoryStack stack = MemoryStack.stackPush()) {

            /* Initialize GLFW and create the window */

            if (!glfwInit()) {
                throw new RuntimeException("Error initializing GLFW");
            }

            // the client (renderer) API is managed by bgfx
            glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API);

            long window = glfwCreateWindow(width, height, title, 0, 0);

            if (window == 0) {
                throw new RuntimeException("Error creating GLFW window");
            }

            glfwSetKeyCallback(window, (windowHnd, key, scancode, action, mods) -> {
                if (action != GLFW_RELEASE) {
                    return;
                }

                switch (key) {
                    case GLFW_KEY_ESCAPE:
                        glfwSetWindowShouldClose(windowHnd, true);
                        break;
                }
            });

            BGFXDemoUtil.reportSupportedRenderers();

            /* Initialize bgfx */

            BGFXInit init = BGFXInit.malloc(stack);
            bgfx_init_ctor(init);
            init
                .type(renderer)
                .vendorId(pciId)
                .deviceId((short)0)
                .callback(useCallbacks ? createCallbacks(stack) : null)
                .allocator(useCustomAllocator ? createAllocator(stack) : null)
                .reset(reset);

            BGFXSwapChain swapChain = init.swapChain().width(width).height(height);
            switch (glfwGetPlatform()) {
                case GLFW_PLATFORM_X11 -> swapChain.ndt(GLFWNativeX11.glfwGetX11Display()).nwh(GLFWNativeX11.glfwGetX11Window(window));
                case GLFW_PLATFORM_WAYLAND -> {
                    init.platformData().type(BGFX_NATIVE_WINDOW_HANDLE_TYPE_WAYLAND);
                    swapChain.ndt(GLFWNativeWayland.glfwGetWaylandDisplay()).nwh(GLFWNativeWayland.glfwGetWaylandWindow(window));
                }
                case GLFW_PLATFORM_COCOA -> swapChain.nwh(GLFWNativeCocoa.glfwGetCocoaWindow(window));
                case GLFW_PLATFORM_WIN32 -> swapChain.nwh(GLFWNativeWin32.glfwGetWin32Window(window));
            }

            if (!bgfx_init(init)) {
                throw new RuntimeException("Error initializing bgfx renderer");
            }

            glfwSetFramebufferSizeCallback(window, (win, w, h) -> {
                if (w > 0 && h > 0) {
                    width = w;
                    height = h;
                    bgfx_reset(reset, swapChain.width(w).height(h));
                }
            });

            if (renderer == BGFX_RENDERER_TYPE_COUNT) {
                renderer = bgfx_get_renderer_type();
            }

            String rendererName = bgfx_get_renderer_name(renderer);
            if ("NULL".equals(rendererName)) {
                throw new RuntimeException("Error identifying bgfx renderer");
            }

            apiLog("bgfx: using renderer '" + rendererName + "'");

            BGFXDemoUtil.configure(renderer);

            bgfx_set_debug(debug, BGFX_INVALID_HANDLE, 1);

            bgfx_set_view_clear(0,
                    BGFX_CLEAR_COLOR | BGFX_CLEAR_DEPTH,
                    0x303030ff,
                    1.0f,
                    0);

            /* Initialize demo specific code */

            try {
                create();
            } catch (IOException e) {
                throw new RuntimeException("Error initializing bgfx demo", e);
            }

            /* Application loop */

            long lastTime;
            long startTime = lastTime = glfwGetTimerValue();

            while (!glfwWindowShouldClose(window)) {

                glfwPollEvents();

                long now = glfwGetTimerValue();
                long frameTime = now - lastTime;
                lastTime = now;

                double freq = glfwGetTimerFrequency();
                double toMs = 1000.0 / freq;

                double time = (now - startTime) / freq;

                bgfx_set_view_rect(0, 0, 0, width, height, 0.0f, 1.0f);

                bgfx_dbg_text_clear(0, false);

                frame((float) time, (float) (frameTime * toMs));

                bgfx_frame(BGFX_FRAME_NONE);
            }

            /* Shutdown */

            dispose();

            bgfx_shutdown();

            if (useCallbacks) {
                freeCallbacks(init);
            }
            if (useCustomAllocator) {
                freeAllocator(init);
            }
            BGFXDemoUtil.dispose();

            glfwFreeCallbacks(window);
            glfwDestroyWindow(window);
            glfwTerminate();
        }
    }

    private void parseArgs(String[] args) {
        if (hasArg(args, "gl")) {
            renderer = BGFX_RENDERER_TYPE_OPENGL;
        } else if (hasArg(args, "vk")) {
            renderer = BGFX_RENDERER_TYPE_VULKAN;
        } else if (hasArg(args, "noop")) {
            renderer = BGFX_RENDERER_TYPE_NOOP;
        } else if (Platform.get() == Platform.WINDOWS) {
            if (hasArg(args, "d3d11")) {
                renderer = BGFX_RENDERER_TYPE_DIRECT3D11;
            } else if (hasArg(args, "d3d12")) {
                renderer = BGFX_RENDERER_TYPE_DIRECT3D12;
            }
        } else if (Platform.get() == Platform.MACOSX) {
            if (hasArg(args, "mtl")) {
                renderer = BGFX_RENDERER_TYPE_METAL;
            }
        } else if (Platform.get() == Platform.LINUX) {
            // bgfx may auto-select Vulkan, but these demos only ship GLSL shaders on Linux.
            renderer = BGFX_RENDERER_TYPE_OPENGL;
        }

        if (hasArg(args, "amd")) {
            pciId = BGFX_PCI_ID_AMD;
        } else if (hasArg(args, "nvidia")) {
            pciId = BGFX_PCI_ID_NVIDIA;
        } else if (hasArg(args, "intel")) {
            pciId = BGFX_PCI_ID_INTEL;
        } else if (hasArg(args, "sw")) {
            pciId = BGFX_PCI_ID_SOFTWARE_RASTERIZER;
        }

        useCallbacks = hasArg(args, "cb");
        useCustomAllocator = hasArg(args, "alloc");
    }

    private static boolean hasArg(String[] args, String arg) {
        String expandArg = "--" + arg;
        for (String a : args) {
            if (expandArg.equalsIgnoreCase(a)) {
                return true;
            }
        }
        return false;
    }

    protected int getWindowWidth() {
        return width;
    }

    protected int getWindowHeight() {
        return height;
    }

    private interface LibC {
        LibC INSTANCE = ffmGenerate(LibC.class, ffmConfigBuilder(MethodHandles.lookup())
                .withSymbolLookup(Linker.nativeLinker().defaultLookup()).build());

        int vsnprintf(@FFMPointer long buffer, long size, @FFMPointer long format, @FFMPointer long args);
        @FFMPointer long memmove(@FFMPointer long dst, @FFMPointer long src, long size);
    }

    private static BGFXCallbackInterface createCallbacks(MemoryStack stack) {
        return BGFXCallbackInterface.calloc(stack)
            .vtbl(BGFXCallbackVtbl.calloc(stack)
                .fatal((_this, _filePath, _line, _code, _str) -> {
                    if (_code == BGFX_FATAL_DEBUG_CHECK) {
                        System.out.println("BREAK"); // set debugger breakpoint
                    } else {
                        System.err.println("Fatal error " + _code + ": " + memUTF8(_str));
                    }
                })
                .trace_vargs((_this, _filePath, _line, _format, _argList) -> {
                    try (MemoryStack frame = MemoryStack.stackPush()) {
                        String filePath = _filePath != NULL ? memUTF8(_filePath) : "[n/a]";
                        ByteBuffer buffer = frame.malloc(1024);
                        int length = LibC.INSTANCE.vsnprintf(memAddress(buffer), buffer.remaining(), _format, _argList);
                        // vsnprintf returns the required length, even when the message was truncated.
                        String message = length < 0 ? memUTF8(_format) : memUTF8(buffer, Math.min(length, buffer.remaining() - 1));
                        apiLog("bgfx: [" + filePath + " (" + _line + ")] - " + message.stripTrailing());
                    }
                })
                .screen_shot((_this, _filePath, _width, _height, _pitch, _format, _data, _size, _yflip) -> {})
            );
    }

    private static void freeCallbacks(BGFXInit init) {
        BGFXCallbackVtbl vtbl = init.callback().vtbl();
        vtbl.fatal().free();
        vtbl.trace_vargs().free();
        vtbl.screen_shot().free();
    }

    private static long NATURAL_ALIGNMENT = 8L;
    private static BGFXAllocatorInterface createAllocator(MemoryStack stack) {
        return BGFXAllocatorInterface.calloc(stack)
            .vtbl(BGFXAllocatorVtbl.calloc(stack)
                .realloc((_this, _ptr, _size, _align, _file, _line) -> {
                    long ptr;
                    if (_size == 0) {
                        if (_ptr != NULL) {
                            if (_align <= NATURAL_ALIGNMENT) {
                                nmemFree(_ptr);
                            } else {
                                alignedFree(_ptr);
                            }
                            apiLog("bgfx: freed memory at address " + Long.toHexString(_ptr));
                        }
                        ptr = NULL;
                    } else if (_ptr == NULL) {
                        ptr = _align <= NATURAL_ALIGNMENT
                            ? nmemAlloc(_size)
                            : alignedAlloc(_size, _align);
                        apiLog("bgfx: allocated " + _size + " [" + _align + "] bytes at address " + Long.toHexString(ptr));
                    } else {
                        ptr = _align <= NATURAL_ALIGNMENT
                            ? nmemRealloc(_ptr, _size)
                            : alignedRealloc(_ptr, _size, _align);
                        apiLog("bgfx: reallocated address " + Long.toHexString(_ptr) + " with " + _size + " [" + _align + "] bytes at address " + Long.toHexString(ptr));
                    }
                    return ptr;
                }));
    }

    private static long align(long pointer, long alignment) {
        return (pointer + (alignment - 1)) & -alignment;
    }

    private static long alignedAlloc(long size, long alignment) {
        long ptr     = nmemAlloc(size + alignment);
        long aligned = align(ptr + Integer.BYTES, alignment);

        memPutInt(aligned - Integer.BYTES, (int)(aligned - ptr));
        return aligned;
    }

    private static void alignedFree(long pointer) {
        nmemFree(pointer - memGetInt(pointer - Integer.BYTES));
    }

    private static long alignedRealloc(long pointer, long size, long alignment) {
        int offset = memGetInt(pointer - Integer.BYTES);

        long ptr     = nmemRealloc(pointer - offset, size + alignment);
        long aligned = align(ptr + Integer.BYTES, alignment);
        if (aligned == pointer) {
            return pointer;
        }

        LibC.INSTANCE.memmove(aligned, ptr + offset, size);
        memPutInt(aligned - Integer.BYTES, (int)(aligned - ptr));
        return aligned;
    }

    private static void freeAllocator(BGFXInit init) {
        BGFXAllocatorVtbl vtbl = init.allocator().vtbl();
        vtbl.realloc().free();
    }

}
