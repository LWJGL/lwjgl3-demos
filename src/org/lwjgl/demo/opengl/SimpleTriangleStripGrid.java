package org.lwjgl.demo.opengl;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL15.*;
import static org.lwjgl.system.MemoryUtil.*;

import java.nio.*;

import org.lwjgl.glfw.*;
import org.lwjgl.opengl.*;
import org.lwjgl.system.*;

/**
 * Rendering a simple GL_TRIANGLE_STRIP grid.
 * 
 * @author Kai Burjack
 */
public class SimpleTriangleStripGrid {
    private int width = 800, height = 600;

    private void run() {
        // Initialize GLFW and create window
        if (!glfwInit())
            throw new IllegalStateException("Unable to initialize GLFW");
        long window = glfwCreateWindow(width, height, "Hello, triangle strip grid!", NULL, NULL);
        if (window == NULL)
            throw new RuntimeException("Failed to create the GLFW window");
        glfwSetKeyCallback(window, new GLFWKeyCallback() {
            public void invoke(long window, int key, int scancode, int action, int mods) {
                if (key == GLFW_KEY_ESCAPE && action == GLFW_RELEASE)
                    glfwSetWindowShouldClose(window, true);
            }
        });
        glfwSetFramebufferSizeCallback(window, new GLFWFramebufferSizeCallback() {
            public void invoke(long window, int w, int h) {
                if (w > 0 && h > 0) {
                    width = w;
                    height = h;
                }
            }
        });
        glfwMakeContextCurrent(window);
        // HiDPI fix:
        try (MemoryStack frame = MemoryStack.stackPush()) {
            IntBuffer framebufferSize = frame.mallocInt(2);
            glfwGetFramebufferSize(window, framebufferSize.slice(0, 1), framebufferSize.slice(1, 1));
            width = framebufferSize.get(0);
            height = framebufferSize.get(1);
        }

        // Tell LWJGL about an active OpenGL context:
        GL.createCapabilities();

        // Initialize some state
        glClearColor(0.3f, 0.45f, 0.72f, 1.0f);
        glEnable(GL_CULL_FACE);
        glPolygonMode(GL_FRONT_AND_BACK, GL_LINE);
        glLoadIdentity();

        int columns = 100, rows = 100;
        glOrtho(0, columns - 1, rows - 1, 0, -1, 1);

        // Build vertices
        FloatBuffer vertices = memAllocFloat(columns * rows * 2);
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < columns; x++) {
                vertices.put(x).put(y);
            }
        }

        // Build indices
        int indexCount = (rows - 1) * columns * 2 + (rows - 2) * 2;
        IntBuffer indices = memAllocInt(indexCount);
        for (int y = 0; y < rows - 1; y++) {
            for (int x = 0; x < columns; x++) {
                indices.put(y * columns + x);
                indices.put((y + 1) * columns + x);
            }
            if (y < rows - 2) {
                indices.put((y + 2) * columns - 1);
                indices.put((y + 1) * columns);
            }
        }

        // Upload to buffer objects
        int vbo = glGenBuffers(), ibo = glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER, vbo);
        glBufferData(GL_ARRAY_BUFFER, vertices.flip(), GL_STATIC_DRAW);
        memFree(vertices);
        glEnableClientState(GL_VERTEX_ARRAY);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER, ibo);
        glBufferData(GL_ELEMENT_ARRAY_BUFFER, indices.flip(), GL_STATIC_DRAW);
        memFree(indices);
        glVertexPointer(2, GL_FLOAT, 0, 0L);

        while (!glfwWindowShouldClose(window)) {
            glViewport(0, 0, width, height);
            glClear(GL_COLOR_BUFFER_BIT);
            glDrawElements(GL_TRIANGLE_STRIP, indexCount, GL_UNSIGNED_INT, 0L);
            glfwSwapBuffers(window);
            glfwPollEvents();
        }
        glfwFreeCallbacks(window);
        glfwDestroyWindow(window);
        glfwTerminate();
    }

    public static void main(String[] args) {
        new SimpleTriangleStripGrid().run();
    }
}
