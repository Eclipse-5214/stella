#version 330
#extension GL_ARB_separate_shader_objects : require

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <stella:lumina_clip.glsl>

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 2) in vec2 guiPos;
layout(location = 3) flat in vec4 clipRect0;
layout(location = 4) flat in vec4 clipRadii0;
layout(location = 5) flat in vec4 clipRect1;
layout(location = 6) flat in vec4 clipRadii1;

layout(location = 0) out vec4 fragColor;

void main() {
  vec4 color = texture(Sampler0, texCoord0) * vertexColor;
  color.a *= clipCoverage(guiPos, clipRect0, clipRadii0) * clipCoverage(guiPos, clipRect1, clipRadii1);
  if (color.a == 0.0) discard;
  fragColor = color * ColorModulator;
}