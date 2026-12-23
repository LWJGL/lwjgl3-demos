/*
 * Copyright LWJGL. All rights reserved.
 * License terms: https://www.lwjgl.org/license
 */
package org.lwjgl.demo.opengl.transform;

import static org.lwjgl.demo.util.IOUtils.ioResourceToByteBuffer;
import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryStack.stackPush;
import static org.lwjgl.system.MemoryUtil.NULL;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;

import org.joml2.Float3;
import org.joml2.Float3x4;
import org.joml2.Float4x4;
import org.joml2.Math;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

/**
 * @author Kai Burjack
 */
public class OrientedQuads {
  static int width = 800;
  static int height = 600;

  public static void main(String[] args) throws IOException {
    if (!glfwInit())
      throw new IllegalStateException("Unable to initialize GLFW");
    long window = glfwCreateWindow(width, height, "Hello oriented quads!", NULL, NULL);
    if (window == NULL)
      throw new RuntimeException("Failed to create the GLFW window");
    glfwSetKeyCallback(window, (wnd, key, scancode, action, mods) -> {
      if (key == GLFW_KEY_ESCAPE && action == GLFW_RELEASE)
        glfwSetWindowShouldClose(window, true);
    });
    glfwSetFramebufferSizeCallback(window, (wnd, w, h) -> {
      width = w;
      height = h;
    });
    try (MemoryStack stack = stackPush()) {
      IntBuffer size = stack.mallocInt(2);
      glfwGetFramebufferSize(window, size.slice(0, 1), size.slice(1, 1));
      width = size.get(0);
      height = size.get(1);
    }
    glfwMakeContextCurrent(window);
    glfwShowWindow(window);
    GL.createCapabilities();

    // set global GL state
    glClearColor(0.6f, 0.7f, 0.8f, 1.0f);
    glEnable(GL_DEPTH_TEST);
    glEnable(GL_TEXTURE_2D);
    glEnable(GL_CULL_FACE);
    glTexEnvi(GL_TEXTURE_ENV, GL_TEXTURE_ENV_MODE, GL_REPLACE);

    // load arrow texture with stb_image
    try (MemoryStack stack = stackPush()) {
      ByteBuffer imageBuffer = ioResourceToByteBuffer("org/lwjgl/demo/opengl/transform/arrow.png", 8 * 1024);
      IntBuffer w1 = stack.mallocInt(1);
      IntBuffer h1 = stack.mallocInt(1);
      IntBuffer c = stack.mallocInt(1);
      ByteBuffer img = STBImage.stbi_load_from_memory(imageBuffer, w1, h1, c, 4);
      int tex = glGenTextures();
      glBindTexture(GL_TEXTURE_2D, tex);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
      glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
      glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA8, 64, 64, 0, GL_RGBA, GL_UNSIGNED_BYTE, img);
      STBImage.stbi_image_free(img);
    }

    Float4x4 projMatrix = new Float4x4();
    Float3x4 viewMatrix = new Float3x4();
    Float3x4 modelMatrix = new Float3x4();
    Float3x4 modelViewMatrix = new Float3x4();
    FloatBuffer fb = BufferUtils.createFloatBuffer(16);

    while (!glfwWindowShouldClose(window)) {
      glViewport(0, 0, width, height);
      projMatrix = Float4x4.makePerspective((float) Math.toRadians(40), (float) width / height, 0.01f, 100.0f);
      glMatrixMode(GL_PROJECTION);
      glLoadMatrixf(projMatrix.store(fb));

      Float3 cameraPosition = new Float3(0, 6, 10);
      viewMatrix = Float3x4.makeLookAt(
          cameraPosition.x(), cameraPosition.y(), cameraPosition.z(),
          0.0f, -1.0f, 0.0f,
          0.0f, 1.0f, 0.0f);
      glMatrixMode(GL_MODELVIEW);
      glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

      // Render some grid of quads at different x and z positions
      for (int x = -2; x <= 2; x++) {
        for (int z = -2; z <= 2; z++) {
          Float3 quadPosition = new Float3(x * 2.0f, 0, z * 2.0f);
          Float3 targetPosition = new Float3();
          Float3 quadToTarget = targetPosition.sub(quadPosition);
          Float3 quadToCamera = cameraPosition.sub(quadPosition);
          modelMatrix = Float3x4
            .makeLookAt(quadPosition, targetPosition, quadToCamera)
            .invert()
            .rotateXYZ((float) Math.toRadians(-90), 0, (float) Math.toRadians(90));
          // instead of rotateXYZ, we can also do: .mapnZnXY()
          /*
          // or:
          modelMatrix = Float3x4
            .makeTranslation(quadPosition)
            .rotateTowards(quadToTarget, quadToCamera)
            .rotateXYZ((float) Math.toRadians(-90), 0, (float) Math.toRadians(-90));
          // instead of rotateXYZ, we can also do: .mapZXY()
          // or:
          quadToTarget = quadToTarget.normalize();
          modelMatrix = Float3x4
            .makeBillboardCylindrical(quadPosition, cameraPosition, quadToTarget)
            .rotateZ((float) Math.toRadians(90));
          // instead of rotateZ, we can also do: .mapYnXZ()
           */
          modelViewMatrix = viewMatrix.mul(modelMatrix);
          glLoadMatrixf(modelViewMatrix.store4x4(fb));
          renderQuad();
        }
      }
      glfwSwapBuffers(window);
      glfwPollEvents();
    }
    glfwFreeCallbacks(window);
    glfwDestroyWindow(window);
    glfwTerminate();
  }

  private static void renderQuad() {
    glBegin(GL_QUADS);
    glTexCoord2f(1, 0);
    glVertex3f(0.5f, -0.5f, 0);
    glTexCoord2f(1, 1);
    glVertex3f(0.5f, 0.5f, 0);
    glTexCoord2f(0, 1);
    glVertex3f(-0.5f, 0.5f, 0);
    glTexCoord2f(0, 0);
    glVertex3f(-0.5f, -0.5f, 0);
    glEnd();
  }
}
