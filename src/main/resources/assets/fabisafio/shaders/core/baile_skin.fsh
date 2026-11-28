#version 150

// Código generado por Claude (Anthropic). Skin con luz y un arcoíris suave encima (la skin se sigue reconociendo),
// y además el mismo giro de tono rápido que el mundo (como las nutrias del prototipo, sin zigzag ni ondas).
// tinte.rgb = luz de la cara; tinte.a = 1 base, 0.5 capa de encima.

uniform sampler2D Sampler0;
uniform float Pintura;
uniform float Arco;
uniform float Giro;

in vec2 uv;
in vec4 tinte;
in vec3 lugar;

out vec4 fragColor;

vec3 tono(float h) {
    return clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
}

vec3 girarTono(vec3 c, float ang) {
    float y = dot(c, vec3(0.299, 0.587, 0.114));
    float i = dot(c, vec3(0.596, -0.274, -0.322));
    float q = dot(c, vec3(0.211, -0.523, 0.312));
    float cs = cos(ang), sn = sin(ang);
    vec2 iq = vec2(i * cs - q * sn, i * sn + q * cs) * 1.25;
    return vec3(y + 0.956 * iq.x + 0.621 * iq.y,
                y - 0.272 * iq.x - 0.647 * iq.y,
                y - 1.106 * iq.x + 1.703 * iq.y);
}

void main() {
    vec4 c = texture(Sampler0, uv);
    if (c.a < (tinte.a > 0.75 ? 0.5 : 0.1)) {
        discard;
    }
    vec3 col = c.rgb * tinte.rgb;
    float l = dot(col, vec3(0.3, 0.59, 0.11));
    vec3 arco = tono(fract((lugar.x * 0.9 - lugar.y * 0.9) * 0.09 + 0.33)) * (0.45 + 1.05 * l);
    col = mix(col, arco, Pintura);
    col = mix(col, clamp(girarTono(col, Giro), 0.0, 1.0), Arco);
    fragColor = vec4(col, tinte.a > 0.75 ? 1.0 : c.a);
}
