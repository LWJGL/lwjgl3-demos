/*
 * Copyright LWJGL. All rights reserved.
 * License terms: https://www.lwjgl.org/license
 */
package org.lwjgl.demo.opengl.raytracing;

import org.joml2.Float3;

public interface Scene {

    Float3[] boxes = {
            /* Walls */
            new Float3(-5.0f, -0.1f, -5.0f), new Float3(5.0f, 0.0f, 5.0f),
            new Float3(-0.5f, 0.0f, -0.5f), new Float3(0.5f, 1.0f, 0.5f),
            new Float3(-5.1f, 0.0f, -5.0f), new Float3(-5.0f, 5.0f, 5.0f),
            new Float3(5.0f, 0.0f, -5.0f), new Float3(5.1f, 5.0f, 5.0f),
            new Float3(-5.0f, 0.0f, -5.1f), new Float3(5.0f, 5.0f, -5.0f),
            new Float3(-5.0f, 0.0f, 5.0f), new Float3(5.0f, 5.0f, 5.1f),
            new Float3(-5.0f, 5.0f, -5.0f), new Float3(5.0f, 5.1f, 5.0f),

            /* Boxes */
            new Float3(-2.5f, 0.0f, -1.5f), new Float3(-1.5f, 1.0f, -0.5f),
            new Float3(-2.5f, 0.0f, 1.5f), new Float3(-1.5f, 1.0f, 2.5f),
            new Float3(1.5f, 0.0f, 1.5f), new Float3(2.5f, 1.0f, 2.5f),
            new Float3(1.5f, 0.0f, -2.5f), new Float3(2.5f, 1.0f, -1.5f)
    };

    Float3[] boxes2 = {
            new Float3(-5.0f, -0.1f, -5.0f), new Float3(5.0f, 0.0f, 5.0f),
            new Float3(-0.5f, 0.0f, -0.5f), new Float3(0.5f, 1.0f, 0.5f),
            new Float3(-2.5f, 0.0f, -1.5f), new Float3(-1.5f, 1.0f, -0.5f),
            new Float3(-2.5f, 0.0f, 1.5f), new Float3(-1.5f, 1.0f, 2.5f),
            new Float3(1.5f, 0.0f, 1.5f), new Float3(2.5f, 1.0f, 2.5f),
            new Float3(1.5f, 0.0f, -2.5f), new Float3(2.5f, 1.0f, -1.5f)
    };

    Float3[] boxes3 = {
            new Float3(-25.0f, -0.1f, -25.0f), new Float3(25.0f, 0.0f, 25.0f),
            new Float3(-2.5f, 0.0f, -1.5f), new Float3(-1.5f, 1.0f, -0.5f), 
            new Float3(-2.5f, 0.0f, 1.5f), new Float3(-1.5f, 1.0f, 2.5f),
            new Float3(1.5f, 0.0f, 1.5f), new Float3(2.5f, 1.0f, 2.5f),
            new Float3(1.5f, 0.0f, -2.5f), new Float3(2.5f, 1.0f, -1.5f)
    };

}
