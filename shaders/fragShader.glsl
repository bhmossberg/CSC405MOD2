#version 460

in float vColorFactor;
out vec4 color;

uniform vec4 solidColor;  // fallback or base
uniform int useVaryingColor;  // 1 to use attribute, 0 for solid

void main(void)
{
	if (useVaryingColor == 1) {
		// Vary color by the attribute (e.g., normalized iteration or y-position)
		float t = clamp(vColorFactor, 0.0, 1.0);
		color = vec4(t, 0.3 + 0.7 * (1.0 - t), 1.0 - t, 1.0);  // blue-to-cyan-to-red gradient
	} else {
		color = solidColor;
	}
}
