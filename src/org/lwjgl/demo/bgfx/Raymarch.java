/*
 * Copyright LWJGL. All rights reserved.
 * License terms: https://www.lwjgl.org/license
 */
package org.lwjgl.demo.bgfx;

import org.joml2.*;
import org.lwjgl.bgfx.*;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import static org.lwjgl.bgfx.BGFX.*;

/**
 * bgfx demo: 03-Raymarch
 * <p>
 * <p>This demo is a Java port of
 * <a href="https://github.com/bkaradzic/bgfx/tree/master/examples/03-raymarch">https://github.com/bkaradzic/bgfx/tree/master/examples/03-raymarch</a>.</p>
 */
public class Raymarch extends Demo {

    private BGFXVertexLayout layout;
    private short program;
    private short uniformMtx;
    private short uniformLightDirTime;

    private Float3x4 view;
    private FloatBuffer viewBuf;
    private Float4x4 proj;
    private FloatBuffer projBuf;

    private Float4x4 ortho;
    private FloatBuffer orthoBuf;
    private Float3x4 mtx;

    private ByteBuffer mtxBuf;
    private ByteBuffer lightDirTimeBuf;

    public static void main(String[] args) {
        new Raymarch().run(args);
    }

    private Raymarch() {
        super("03-Raymarch");
    }

    private void renderScreenSpaceQuad(long encoder, int _view, short _program, float _x, float _y, float _width, float _height) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            BGFXTransientVertexBuffer tvb = BGFXTransientVertexBuffer.calloc(stack);
            BGFXTransientIndexBuffer tib = BGFXTransientIndexBuffer.calloc(stack);

            if (bgfx_alloc_transient_buffers(tvb, layout, 4, tib, 6, false)) {
                ByteBuffer vertex = tvb.data();

                float zz = 0.0f;

                float minx = _x;
                float maxx = _x + _width;
                float miny = _y;
                float maxy = _y + _height;

                float minu = -1.0f;
                float minv = -1.0f;
                float maxu = 1.0f;
                float maxv = 1.0f;

                vertex.putFloat(minx);
                vertex.putFloat(miny);
                vertex.putFloat(zz);
                vertex.putInt(0xff0000ff);
                vertex.putFloat(minu);
                vertex.putFloat(minv);

                vertex.putFloat(maxx);
                vertex.putFloat(miny);
                vertex.putFloat(zz);
                vertex.putInt(0xff00ff00);
                vertex.putFloat(maxu);
                vertex.putFloat(minv);

                vertex.putFloat(maxx);
                vertex.putFloat(maxy);
                vertex.putFloat(zz);
                vertex.putInt(0xffff0000);
                vertex.putFloat(maxu);
                vertex.putFloat(maxv);

                vertex.putFloat(minx);
                vertex.putFloat(maxy);
                vertex.putFloat(zz);
                vertex.putInt(0xffffffff);
                vertex.putFloat(minu);
                vertex.putFloat(maxv);

                ByteBuffer indices = tib.data();

                indices.putShort((short) 0);
                indices.putShort((short) 2);
                indices.putShort((short) 1);
                indices.putShort((short) 0);
                indices.putShort((short) 3);
                indices.putShort((short) 2);

                bgfx_encoder_set_state(encoder, BGFX_STATE_DEFAULT, 0);

                indices.flip();
                bgfx_encoder_set_transient_index_buffer(encoder, tib, 0, 6);

                vertex.flip();
                bgfx_encoder_set_transient_vertex_buffer(encoder, 0, tvb, 0, 4);

                bgfx_encoder_submit(encoder, _view, _program, 0, 0);
            }
        }
    }

    @Override
    protected void create() throws IOException {
        layout = BGFXDemoUtil.createVertexLayout(false, true, 1);

        uniformMtx = bgfx_create_uniform("u_mtx", BGFX_UNIFORM_TYPE_MAT4, 1);
        uniformLightDirTime = bgfx_create_uniform("u_lightDirTime", BGFX_UNIFORM_TYPE_VEC4, 1);

        short vs = BGFXDemoUtil.loadShader("vs_raymarching");
        short fs = BGFXDemoUtil.loadShader("fs_raymarching");

        program = bgfx_create_program(vs, fs, true);

        viewBuf = MemoryUtil.memAllocFloat(16);
        projBuf = MemoryUtil.memAllocFloat(16);

        orthoBuf = MemoryUtil.memAllocFloat(16);

        mtxBuf = MemoryUtil.memAlloc(16 * 4);
        lightDirTimeBuf = MemoryUtil.memAlloc(4 * 4);
    }

    @Override
    protected void frame(float time, float frameTime) {
        bgfx_set_view_rect(1, 0, 0, getWindowWidth(), getWindowHeight(), 0.0f, 1.0f);

        BGFXDemoUtil.debugText(0, 1, 0x4f, "bgfx/examples/03-raymarch");
        BGFXDemoUtil.debugText(0, 2, 0x6f, "Description: Updating shader uniforms.");
        BGFXDemoUtil.debugText(0, 3, 0x0f, String.format("Frame: % 7.3f[ms]", frameTime));

        view = BGFXDemoUtil.lookAt(new Float3(0.0f, 0.0f, 0.0f), new Float3(0.0f, 0.0f, -15.0f));
        proj = BGFXDemoUtil.perspective(60.0f, getWindowWidth(), getWindowHeight(), 0.1f, 100.0f);

        bgfx_set_view_transform(0, view.store4x4(viewBuf), proj.store(projBuf));

        ortho = BGFXDemoUtil.ortho(0.0f, 1280.0f, 720.0f, 0.0f, 0.0f, 100.0f);
        bgfx_set_view_transform(1, null, ortho.store(orthoBuf));

        mtx = Float3x4.makeRotationXYZ(time, time * 0.37f, 0.0f);
        Float4x4 mtxInv = mtx.invert().to4x4();

        Float4 lightDirModel = new Float4(-0.4f, -0.5f, -1.0f, 0.0f);
        Float4 lightDirModelN = lightDirModel.normalize();

        Float4 lightDirTime = lightDirModelN.preMul(mtxInv).withW(time);

        long encoder = bgfx_encoder_begin(false);

        bgfx_encoder_touch(encoder, 0);

        lightDirTime.store(lightDirTimeBuf);
        bgfx_encoder_set_uniform(encoder, uniformLightDirTime, lightDirTimeBuf, 1);

        bgfx_encoder_set_uniform(encoder, uniformMtx, 
            proj.mul(view)
                .mul(mtx)
                .invert()
                .store(mtxBuf), 1);

        renderScreenSpaceQuad(encoder, 1, program, 0.0f, 0.0f, 1280.0f, 720.0f);

        bgfx_encoder_end(encoder);
    }

    @Override
    protected void dispose() {
        MemoryUtil.memFree(viewBuf);
        MemoryUtil.memFree(projBuf);
        MemoryUtil.memFree(orthoBuf);
        MemoryUtil.memFree(mtxBuf);
        MemoryUtil.memFree(lightDirTimeBuf);

        bgfx_destroy_program(program);
        bgfx_destroy_uniform(uniformMtx);
        bgfx_destroy_uniform(uniformLightDirTime);

        layout.free();
    }

}
