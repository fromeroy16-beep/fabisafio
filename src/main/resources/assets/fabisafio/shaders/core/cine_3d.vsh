#version 150

// Código generado por Claude (Anthropic). Cinemáticas del Momento Peñis: escena grabada del visor (three.js).

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat4 Modelo;

out vec3 mundo;
out vec2 uv;
out vec4 tinte;
out vec3 normal;

void main() {
    vec4 w = Modelo * vec4(Position, 1.0);
    mundo = w.xyz;
    gl_Position = ProjMat * ModelViewMat * w;
    uv = UV0;
    tinte = Color;
    normal = mat3(transpose(inverse(Modelo))) * Normal;
}
