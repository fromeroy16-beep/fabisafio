#version 150
// Código generado por Claude (Anthropic).
// Momento Peñis: la pantalla "levemente corrompida". De vez en cuando (no siempre) aparecen unas pocas franjas
// pequeñas en sitios al azar que se corren hacia un lado, con los colores un poco separados. Solo hacia los lados,
// sin temblor ni zoom. Fuerza (0..1) es la entrada y salida.

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Tiempo;
uniform float Fuerza;

in vec2 texCoord;
out vec4 fragColor;

const float VENTANAS = 1.4;   // ventanas por segundo en las que puede salir una falla
const float SALE = 0.5;       // en qué parte de las ventanas sale (0.5 = la mitad)
const float CAMBIOS = 14.0;   // la forma de la falla cambia unas 14 veces por segundo
const float CORRE = 0.035;    // lo que más se corre una franja (fracción del ancho)

float azar(float n) {
    return fract(sin(n * 127.1 + 311.7) * 43758.5453);
}

void main() {
    vec2 uv = texCoord;
    vec4 base = texture(DiffuseSampler, uv);
    float v = floor(Tiempo * VENTANAS);
    float en = fract(Tiempo * VENTANAS);
    float ini = azar(v + 7.7) * 0.6;
    float dura = 0.1 + azar(v + 1.3) * 0.25;
    float hay = step(SALE, azar(v + 3.1)) * step(ini, en) * step(en, ini + dura) * Fuerza;
    if (hay <= 0.0) {
        fragColor = vec4(base.rgb, 1.0);
        return;
    }
    float corte = floor(Tiempo * CAMBIOS);
    float corre = 0.0;
    float dentro = 0.0;
    for (int i = 0; i < 4; i++) {
        float k = corte * 4.0 + float(i) * 1.37 + v * 17.0;
        float y0 = azar(k + 0.1);
        float alto = 0.01 + azar(k + 0.2) * 0.05;
        float x0 = azar(k + 0.3) * 0.85 - 0.1;
        float ancho = 0.12 + azar(k + 0.4) * 0.5;
        float b = step(y0, uv.y) * step(uv.y, y0 + alto) * step(x0, uv.x) * step(uv.x, x0 + ancho) * step(0.3, azar(k + 0.5));
        corre += (azar(k + 0.6) - 0.5) * 2.0 * CORRE * b;
        dentro = max(dentro, b);
    }
    dentro *= hay;
    if (dentro <= 0.0) {
        fragColor = vec4(base.rgb, 1.0);
        return;
    }
    vec2 u2 = vec2(uv.x + corre * hay, uv.y);
    float s = 0.004 * dentro;
    vec3 c = vec3(texture(DiffuseSampler, u2 + vec2(s, 0.0)).r, texture(DiffuseSampler, u2).g,
        texture(DiffuseSampler, u2 - vec2(s, 0.0)).b);
    fragColor = vec4(c, 1.0);
}
