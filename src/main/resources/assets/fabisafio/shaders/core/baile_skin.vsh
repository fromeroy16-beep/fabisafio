#version 150

// Código generado por Claude (Anthropic). Bailarines del Momento Chamis: la escena ya viene armada, solo falta la cámara.

in vec3 Position;
in vec2 UV0;
in vec4 Color;

uniform mat4 Proy;

out vec2 uv;
out vec4 tinte;
out vec3 lugar;

void main() {
    gl_Position = Proy * vec4(Position, 1.0);
    uv = UV0;
    tinte = Color;
    lugar = Position;
}
