package com.example.game

import android.opengl.GLES20
import android.util.Log

/**
 * Compiles and wraps the two OpenGL ES 2.0 shaders:
 *  - LitShader: Static hemisphere fill + fixed directional wrap shading + distance fog (no dynamic lights)
 *  - UnlitShader: Sky gradient, flames, ground vision cones, contact shadows, and footstep ripples
 */
class GlShaders {
    val litProgram: Int
    val unlitProgram: Int

    // Lit shader handles
    val litPosLoc: Int
    val litNormalLoc: Int
    val litUvLoc: Int
    val litMvpLoc: Int
    val litModelLoc: Int
    val litColorLoc: Int
    val litUseTexLoc: Int
    val litTexLoc: Int
    val litUvScaleLoc: Int
    val litSunDirLoc: Int
    val litFillDirLoc: Int
    val litSunColorLoc: Int
    val litFogColorLoc: Int
    val litFogDensityLoc: Int
    val litCamPosLoc: Int
    val litAmbientTopLoc: Int
    val litAmbientBotLoc: Int
    val litEmissiveLoc: Int
    val litSpecularLoc: Int

    // Unlit shader handles
    val unlitPosLoc: Int
    val unlitUvLoc: Int
    val unlitMvpLoc: Int
    val unlitColorLoc: Int
    val unlitUseTexLoc: Int
    val unlitTexLoc: Int

    // GL-thread state cache to minimize driver overhead on Android GPUs
    private var boundProgram = 0
    private var boundVbo = 0
    private var boundTex0 = -1
    private var cullFaceEnabled = true

    init {
        litProgram = linkProgram(LIT_VERT, LIT_FRAG)
        litPosLoc = GLES20.glGetAttribLocation(litProgram, "aPos")
        litNormalLoc = GLES20.glGetAttribLocation(litProgram, "aNormal")
        litUvLoc = GLES20.glGetAttribLocation(litProgram, "aUv")
        litMvpLoc = GLES20.glGetUniformLocation(litProgram, "uMvp")
        litModelLoc = GLES20.glGetUniformLocation(litProgram, "uModel")
        litColorLoc = GLES20.glGetUniformLocation(litProgram, "uColor")
        litUseTexLoc = GLES20.glGetUniformLocation(litProgram, "uUseTex")
        litTexLoc = GLES20.glGetUniformLocation(litProgram, "uTex")
        litUvScaleLoc = GLES20.glGetUniformLocation(litProgram, "uUvScale")
        litSunDirLoc = GLES20.glGetUniformLocation(litProgram, "uSunDir")
        litFillDirLoc = GLES20.glGetUniformLocation(litProgram, "uFillDir")
        litSunColorLoc = GLES20.glGetUniformLocation(litProgram, "uSunColor")
        litFogColorLoc = GLES20.glGetUniformLocation(litProgram, "uFogColor")
        litFogDensityLoc = GLES20.glGetUniformLocation(litProgram, "uFogDensity")
        litCamPosLoc = GLES20.glGetUniformLocation(litProgram, "uCamPos")
        litAmbientTopLoc = GLES20.glGetUniformLocation(litProgram, "uAmbientTop")
        litAmbientBotLoc = GLES20.glGetUniformLocation(litProgram, "uAmbientBot")
        litEmissiveLoc = GLES20.glGetUniformLocation(litProgram, "uEmissive")
        litSpecularLoc = GLES20.glGetUniformLocation(litProgram, "uSpecular")
        GLES20.glUseProgram(litProgram)
        GLES20.glUniform1i(litTexLoc, 0)
        GLES20.glUniform1f(litSpecularLoc, 0.08f)

        unlitProgram = linkProgram(UNLIT_VERT, UNLIT_FRAG)
        unlitPosLoc = GLES20.glGetAttribLocation(unlitProgram, "aPos")
        unlitUvLoc = GLES20.glGetAttribLocation(unlitProgram, "aUv")
        unlitMvpLoc = GLES20.glGetUniformLocation(unlitProgram, "uMvp")
        unlitColorLoc = GLES20.glGetUniformLocation(unlitProgram, "uColor")
        unlitUseTexLoc = GLES20.glGetUniformLocation(unlitProgram, "uUseTex")
        unlitTexLoc = GLES20.glGetUniformLocation(unlitProgram, "uTex")
        GLES20.glUseProgram(unlitProgram)
        GLES20.glUniform1i(unlitTexLoc, 0)
        GLES20.glUseProgram(0)
    }

    fun useLit() {
        if (boundProgram != litProgram) {
            if (boundProgram == unlitProgram) {
                GLES20.glDisableVertexAttribArray(unlitPosLoc)
                GLES20.glDisableVertexAttribArray(unlitUvLoc)
            }
            boundProgram = litProgram
            boundVbo = 0
            GLES20.glUseProgram(litProgram)
            GLES20.glEnableVertexAttribArray(litPosLoc)
            GLES20.glEnableVertexAttribArray(litNormalLoc)
            GLES20.glEnableVertexAttribArray(litUvLoc)
        }
    }

    fun useUnlit() {
        if (boundProgram != unlitProgram) {
            if (boundProgram == litProgram) {
                GLES20.glDisableVertexAttribArray(litPosLoc)
                GLES20.glDisableVertexAttribArray(litNormalLoc)
                GLES20.glDisableVertexAttribArray(litUvLoc)
            }
            boundProgram = unlitProgram
            boundVbo = 0
            GLES20.glUseProgram(unlitProgram)
            GLES20.glEnableVertexAttribArray(unlitPosLoc)
            GLES20.glEnableVertexAttribArray(unlitUvLoc)
        }
    }

    fun bindTexture0(texId: Int) {
        if (texId != 0 && boundTex0 != texId) {
            boundTex0 = texId
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        }
    }

    fun setCullFace(enabled: Boolean) {
        if (cullFaceEnabled != enabled) {
            cullFaceEnabled = enabled
            if (enabled) {
                GLES20.glEnable(GLES20.GL_CULL_FACE)
            } else {
                GLES20.glDisable(GLES20.GL_CULL_FACE)
            }
        }
    }

    fun drawVboLit(vboId: Int, vertexCount: Int) {
        if (boundProgram != litProgram) useLit()
        if (boundVbo != vboId) {
            boundVbo = vboId
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
            GLES20.glVertexAttribPointer(litPosLoc, 3, GLES20.GL_FLOAT, false, 32, 0)
            GLES20.glVertexAttribPointer(litNormalLoc, 3, GLES20.GL_FLOAT, false, 32, 12)
            GLES20.glVertexAttribPointer(litUvLoc, 2, GLES20.GL_FLOAT, false, 32, 24)
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    fun drawVboUnlit(vboId: Int, vertexCount: Int) {
        if (boundProgram != unlitProgram) useUnlit()
        if (boundVbo != vboId) {
            boundVbo = vboId
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
            GLES20.glVertexAttribPointer(unlitPosLoc, 3, GLES20.GL_FLOAT, false, 32, 0)
            GLES20.glVertexAttribPointer(unlitUvLoc, 2, GLES20.GL_FLOAT, false, 32, 24)
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    fun drawIndexedLit(vboId: Int, eboId: Int, indexCount: Int) {
        if (boundProgram != litProgram) useLit()
        boundVbo = vboId
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glVertexAttribPointer(litPosLoc, 3, GLES20.GL_FLOAT, false, 32, 0)
        GLES20.glVertexAttribPointer(litNormalLoc, 3, GLES20.GL_FLOAT, false, 32, 12)
        GLES20.glVertexAttribPointer(litUvLoc, 2, GLES20.GL_FLOAT, false, 32, 24)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, eboId)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        boundVbo = 0
    }

    fun drawIndexedUnlit(vboId: Int, eboId: Int, indexCount: Int) {
        if (boundProgram != unlitProgram) useUnlit()
        boundVbo = vboId
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glVertexAttribPointer(unlitPosLoc, 3, GLES20.GL_FLOAT, false, 32, 0)
        GLES20.glVertexAttribPointer(unlitUvLoc, 2, GLES20.GL_FLOAT, false, 32, 24)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, eboId)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        boundVbo = 0
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e("GlShaders", "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    private fun linkProgram(vertSrc: String, fragSrc: String): Int {
        val v = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val f = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, v)
        GLES20.glAttachShader(prog, f)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("GlShaders", "Program link error: ${GLES20.glGetProgramInfoLog(prog)}")
        }
        GLES20.glDeleteShader(v)
        GLES20.glDeleteShader(f)
        return prog
    }

    companion object {
        private const val LIT_VERT = """
            uniform mat4 uMvp;
            uniform mat4 uModel;
            uniform vec2 uUvScale;
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            void main() {
                vec4 worldPos = uModel * vec4(aPos, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize((uModel * vec4(aNormal, 0.0)).xyz);
                vUv = aUv * uUvScale;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val LIT_FRAG = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uUseTex;
            uniform sampler2D uTex;
            uniform vec3 uSunDir;
            uniform vec3 uFillDir;
            uniform vec3 uSunColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCamPos;
            uniform vec3 uAmbientTop;
            uniform vec3 uAmbientBot;
            uniform vec3 uEmissive;
            uniform float uSpecular;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            void main() {
                vec4 tex = (uUseTex > 0.01) ? mix(vec4(1.0), texture2D(uTex, vUv), uUseTex) : vec4(1.0);
                vec3 base = uColor.rgb * tex.rgb;
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCamPos - vWorldPos);

                // Hemisphere ambient fill
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 lighting = mix(uAmbientBot, uAmbientTop, hemi);

                // Directional wrap shading for clear 3D form & PS2 bevel readability
                float ndl = clamp((dot(N, uSunDir) + 0.28) / 1.28, 0.0, 1.0);
                lighting += uSunColor * ndl * 0.62;

                // Subtle cool sky fill so shadow faces stay readable yet moody
                float fillNdl = clamp(dot(N, uFillDir) * 0.5 + 0.5, 0.0, 1.0);
                lighting += vec3(0.36, 0.40, 0.50) * fillNdl * 0.18;

                // Subtle PS2 rim highlight + Blinn-Phong metallic glint (steel blades, helm, brooches)
                vec3 H = normalize(uSunDir + V);
                float specPow = mix(10.0, 32.0, clamp(uSpecular, 0.0, 1.0));
                float spec = pow(max(dot(N, H), 0.0), specPow) * uSpecular * 0.72;
                float rim = pow(clamp(1.0 - max(dot(N, V), 0.0), 0.0, 1.0), 3.0) * (0.06 + uSpecular * 0.14);

                vec3 color = base * lighting + uSunColor * (spec + rim) + uEmissive;
                float camDist = length(uCamPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-camDist * uFogDensity), 0.0, 0.80);
                color = mix(color, uFogColor, fogFactor);
                gl_FragColor = vec4(color, uColor.a * tex.a);
            }
        """

        private const val UNLIT_VERT = """
            uniform mat4 uMvp;
            attribute vec3 aPos;
            attribute vec2 aUv;
            varying vec2 vUv;
            void main() {
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val UNLIT_FRAG = """
            precision mediump float;
            uniform vec4 uColor;
            uniform float uUseTex;
            uniform sampler2D uTex;
            varying vec2 vUv;
            void main() {
                vec4 tex = (uUseTex > 0.01) ? mix(vec4(1.0), texture2D(uTex, vUv), uUseTex) : vec4(1.0);
                gl_FragColor = uColor * tex;
            }
        """
    }
}
