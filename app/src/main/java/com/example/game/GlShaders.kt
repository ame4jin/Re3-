package com.example.game

import android.opengl.GLES20
import android.util.Log

/**
 * Compiles and wraps the two OpenGL ES 2.0 shaders:
 *  - LitShader: Dark dungeon ambient + up to 8 dynamic flickering torch point lights + distance fog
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
    val litTorchCountLoc: Int
    val litTorchPosLoc: Int
    val litTorchIntensityLoc: Int
    val litTorchColorLoc: Int
    val litPlayerLightPosLoc: Int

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
        litTorchCountLoc = GLES20.glGetUniformLocation(litProgram, "uTorchCount")
        litTorchPosLoc = GLES20.glGetUniformLocation(litProgram, "uTorchPos")
        litTorchIntensityLoc = GLES20.glGetUniformLocation(litProgram, "uTorchIntensity")
        litTorchColorLoc = GLES20.glGetUniformLocation(litProgram, "uTorchColor")
        litPlayerLightPosLoc = GLES20.glGetUniformLocation(litProgram, "uPlayerLightPos")
        GLES20.glUseProgram(litProgram)
        GLES20.glUniform1i(litTexLoc, 0)
        GLES20.glUniform1f(litSpecularLoc, 0.08f)
        GLES20.glUniform1i(litTorchCountLoc, 0)
        GLES20.glUniform3f(litTorchColorLoc, 1.0f, 0.56f, 0.22f)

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
            uniform int uTorchCount;
            uniform vec3 uTorchPos[8];
            uniform float uTorchIntensity[8];
            uniform vec3 uTorchColor;
            uniform vec3 uPlayerLightPos;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec2 vUv;
            void main() {
                vec4 tex = (uUseTex > 0.01) ? mix(vec4(1.0), texture2D(uTex, vUv), uUseTex) : vec4(1.0);
                vec3 base = uColor.rgb * tex.rgb;
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCamPos - vWorldPos);

                // Minimal dark ambient floor indoors
                float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
                vec3 lighting = mix(uAmbientBot, uAmbientTop, hemi);

                // Bright cool moonlight across the open-air Courtyard, Watchtower exterior & Escape Arena (X: -24.5..16.5, Z: -19.5..1.2)
                float cyX = smoothstep(-25.0, -23.0, vWorldPos.x) * (1.0 - smoothstep(15.5, 17.5, vWorldPos.x));
                float cyZ = smoothstep(-20.0, -18.0, vWorldPos.z) * (1.0 - smoothstep(0.2, 1.8, vWorldPos.z));
                float courtyardMask = cyX * cyZ;
                float moonNdl = clamp((dot(N, uSunDir) + 0.36) / 1.36, 0.0, 1.0);
                lighting += vec3(0.46, 0.54, 0.68) * (courtyardMask * (0.58 + 0.42 * moonNdl));

                // Very faint directional moonlight wrap everywhere else so silhouettes stay faintly readable
                float ndl = clamp((dot(N, uSunDir) + 0.24) / 1.24, 0.0, 1.0);
                lighting += uSunColor * ndl * 0.45;

                float fillNdl = clamp(dot(N, uFillDir) * 0.5 + 0.5, 0.0, 1.0);
                lighting += vec3(0.18, 0.22, 0.34) * fillNdl * (0.05 + courtyardMask * 0.14);

                float specPow = mix(10.0, 32.0, clamp(uSpecular, 0.0, 1.0));
                vec3 H = normalize(uSunDir + V);
                float spec = pow(max(dot(N, H), 0.0), specPow) * uSpecular * (0.25 + courtyardMask * 0.48);
                float rim = pow(clamp(1.0 - max(dot(N, V), 0.0), 0.0, 1.0), 3.0) * (0.025 + courtyardMask * 0.08 + uSpecular * 0.06);
                vec3 specLight = (uSunColor + vec3(0.22, 0.28, 0.40) * courtyardMask) * (spec + rim);

                // Dynamic flickering torch/brazier point lights (extended reach)
                for (int i = 0; i < 8; i++) {
                    if (i >= uTorchCount) break;
                    vec3 L = uTorchPos[i] - vWorldPos;
                    float distSq = dot(L, L);
                    float dist = sqrt(distSq + 0.0001);
                    vec3 lDir = L / dist;
                    float rangeFade = clamp(1.0 - dist / 12.6, 0.0, 1.0);
                    float atten = uTorchIntensity[i] * (rangeFade * rangeFade) / (1.0 + 0.18 * dist + 0.14 * distSq);
                    float tNdl = clamp((dot(N, lDir) + 0.26) / 1.26, 0.0, 1.0);
                    lighting += uTorchColor * (atten * (0.30 + 0.70 * tNdl));
                    vec3 tH = normalize(lDir + V);
                    float tSpec = pow(max(dot(N, tH), 0.0), specPow) * uSpecular * atten * 0.90;
                    specLight += uTorchColor * tSpec;
                }

                // Subtle Dark Souls-style close personal aura around the player
                vec3 pL = uPlayerLightPos - vWorldPos;
                float pDistSq = dot(pL, pL);
                float pDist = sqrt(pDistSq + 0.0001);
                vec3 pDir = pL / pDist;
                float pFade = clamp(1.0 - pDist / 3.4, 0.0, 1.0);
                float pAtten = 0.62 * (pFade * pFade) / (1.0 + 0.45 * pDist + 0.42 * pDistSq);
                float pNdl = clamp((dot(N, pDir) + 0.45) / 1.45, 0.0, 1.0);
                lighting += vec3(0.76, 0.72, 0.64) * (pAtten * (0.45 + 0.55 * pNdl));

                vec3 color = base * lighting + specLight + uEmissive;
                float camDist = length(uCamPos - vWorldPos);
                float effFog = uFogDensity * (1.0 - courtyardMask * 0.48);
                float fogFactor = clamp(1.0 - exp(-camDist * effFog), 0.0, 0.85);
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
