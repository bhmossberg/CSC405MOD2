#version 430

layout (location = 0) in vec2 position;
layout (location = 1) in float colorAttr;  // optional: for varying color by generation or position

out float vColorFactor;

void main(void)
{
	gl_Position = vec4(position, 0.0, 1.0);
	gl_PointSize = 1.5;
	vColorFactor = colorAttr;  // pass through for fragment
}
