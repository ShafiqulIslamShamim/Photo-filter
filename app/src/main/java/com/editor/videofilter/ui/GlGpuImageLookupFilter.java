package com.editor.videofilter.ui;

import android.graphics.Bitmap;
import android.opengl.GLES20;
import com.daasuu.gpuv.egl.filter.GlFilter;
import java.nio.ByteBuffer;

public class GlGpuImageLookupFilter extends GlFilter {

  private int lutTextureId = -1;
  private int slices = 8;
  private float blueScale = 63f;
  private float texelSize = 1.0f / 512.0f; // default
  private float intensity = 1.0f;

  public GlGpuImageLookupFilter(Bitmap lutBitmap) {
    super(DEFAULT_VERTEX_SHADER, FRAGMENT_SHADER);
    setupLut(lutBitmap);
  }

  // ফ্র্যাগমেন্ট শেডার
  private static final String FRAGMENT_SHADER =
      "precision mediump float;\n"
          + "varying vec2 vTextureCoord;\n"
          + "uniform sampler2D sTexture;\n"
          + "uniform sampler2D lutTexture;\n"
          + "uniform float slices;\n"
          + "uniform float blueScale;\n"
          + "uniform float texelSize;\n"
          + "uniform float intensity;\n"
          + "\n"
          + "void main() {\n"
          + "  vec4 textureColor = texture2D(sTexture, vTextureCoord);\n"
          + "\n"
          + "  float blueColor = textureColor.b * blueScale;\n"
          + "\n"
          + "  vec2 quad1;\n"
          + "  quad1.y = floor(floor(blueColor) / slices);\n"
          + "  quad1.x = floor(blueColor) - (quad1.y * slices);\n"
          + "\n"
          + "  vec2 quad2;\n"
          + "  quad2.y = floor(ceil(blueColor) / slices);\n"
          + "  quad2.x = ceil(blueColor) - (quad2.y * slices);\n"
          + "\n"
          + "  float texX = (quad1.x * slices + textureColor.r * (slices - 1.0) + 0.5) *"
          + " texelSize;\n"
          + "  float texY = (quad1.y * slices + textureColor.g * (slices - 1.0) + 0.5) *"
          + " texelSize;\n"
          + "  vec4 newColor1 = texture2D(lutTexture, vec2(texX, texY));\n"
          + "\n"
          + "  texX = (quad2.x * slices + textureColor.r * (slices - 1.0) + 0.5) * texelSize;\n"
          + "  texY = (quad2.y * slices + textureColor.g * (slices - 1.0) + 0.5) * texelSize;\n"
          + "  vec4 newColor2 = texture2D(lutTexture, vec2(texX, texY));\n"
          + "\n"
          + "  vec4 lutColor = mix(newColor1, newColor2, fract(blueColor));\n"
          + "\n"
          + "  gl_FragColor = mix(textureColor, vec4(lutColor.rgb, textureColor.a), intensity);\n"
          + "}";

  // LUT Bitmap load + auto slice detect
  private void setupLut(Bitmap lutBitmap) {
    if (lutBitmap == null) return;

    int size = lutBitmap.getWidth(); // assume square
    int root = (int) Math.round(Math.sqrt(size));
    if (root * root == size) {
      slices = root;
    } else {
      slices = 8; // fallback
    }
    blueScale = slices * slices - 1f;
    texelSize = 1.0f / (float) size;

    // upload bitmap to OpenGL texture
    int[] textureIds = new int[1];
    GLES20.glGenTextures(1, textureIds, 0);
    lutTextureId = textureIds[0];

    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTextureId);
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
    GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);

    int[] pixels = new int[size * size];
    lutBitmap.getPixels(pixels, 0, size, 0, 0, size, size);

    ByteBuffer buffer = ByteBuffer.allocateDirect(pixels.length * 4);
    buffer.asIntBuffer().put(pixels);
    buffer.position(0);

    GLES20.glTexImage2D(
        GLES20.GL_TEXTURE_2D,
        0,
        GLES20.GL_RGBA,
        size,
        size,
        0,
        GLES20.GL_RGBA,
        GLES20.GL_UNSIGNED_BYTE,
        buffer);

    GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0);
  }

  @Override
  public void onDraw() {
    if (lutTextureId != -1) {
      GLES20.glActiveTexture(GLES20.GL_TEXTURE1);
      GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, lutTextureId);
      GLES20.glUniform1i(getHandle("lutTexture"), 1);
    }

    GLES20.glUniform1f(getHandle("slices"), (float) slices);
    GLES20.glUniform1f(getHandle("blueScale"), blueScale);
    GLES20.glUniform1f(getHandle("intensity"), intensity);
    GLES20.glUniform1f(getHandle("texelSize"), texelSize);
  }

  // ✅ বাইরে থেকে intensity set করার মেথড
  public void setIntensity(float intensity) {
    this.intensity = Math.max(0f, Math.min(1f, intensity)); // clamp 0-1
  }
}
