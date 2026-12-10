#version 330
#extension GL_ARB_separate_shader_objects : require

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec4 ClipRect0;
layout(location = 4) in vec4 ClipRadii0;
layout(location = 5) in vec4 ClipRect1;
layout(location = 6) in vec4 ClipRadii1;

layout(location = 0) out vec2 texCoord0;
layout(location = 1) out vec4 vertexColor;
layout(location = 2) out vec2 guiPos;
layout(location = 3) flat out vec4 clipRect0;
layout(location = 4) flat out vec4 clipRadii0;
layout(location = 5) flat out vec4 clipRect1;
layout(location = 6) flat out vec4 clipRadii1;

void main() {
  gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
  texCoord0 = UV0;
  vertexColor = Color;
  guiPos = Position.xy;
  clipRect0 = ClipRect0; clipRadii0 = ClipRadii0;
  clipRect1 = ClipRect1; clipRadii1 = ClipRadii1;
}