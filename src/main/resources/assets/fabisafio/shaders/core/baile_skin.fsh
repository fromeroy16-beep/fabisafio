#version 150

// Código generado por Claude (Anthropic). Skin con luz y un arcoíris suave encima (la skin se sigue reconociendo).
// tinte.rgb = luz de la cara; tinte.a = 1 base, 0.5 capa de encima.

uniform sampler2D Sampler0;
uniform float Arco;

in vec2 uv;
in vec4 tinte;
in vec3 lugar;

out vec4 fragColor;

vec3 tono(float h) {
    return clamp(abs(mod(h * 6.0 + vec3(0.0, 4.0, 2.0), 6.0) - 3.0) - 1.0, 0.0, 1.0);
}

void main() {
    vec4 c = texture(Sampler0, uv);
    if (c.a < (tinte.a > 0.75 ? 0.5 : 0.1)) {
        discard;
    }
    vec3 col = c.rgb * tinte.rgb;
    float l = dot(col, vec3(0.3, 0.59, 0.11));
    vec3 arco = tono(fract((lugar.x * 0.9 - lugar.y * 0.9) * 0.09 + 0.33)) * (0.45 + 1.05 * l);
    fragColor = vec4(mix(col, arco, Arco), tinte.a > 0.75 ? 1.0 : c.a);
}
