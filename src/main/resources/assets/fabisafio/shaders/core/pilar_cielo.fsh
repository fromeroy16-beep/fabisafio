#version 150

// El cielo del Pilar de Misiones: negro liso.
// Espacio = cuánto tapa el mundo (0 nada, 1 todo negro).

in vec3 dir;

uniform float Espacio;

out vec4 fragColor;

void main() {
    fragColor = vec4(0.0, 0.0, 0.0, clamp(Espacio, 0.0, 1.0));
}
