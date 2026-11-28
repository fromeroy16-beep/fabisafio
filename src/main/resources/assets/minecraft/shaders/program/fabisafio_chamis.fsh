#version 150

// Código generado por Claude (Anthropic). Momento Chamis: toda la pantalla gira de tono despacio,
// un poco más saturada y con un zoom muy leve (como el modo "suaves" del visor).

uniform sampler2D DiffuseSampler;
uniform float Giro;
uniform float Fuerza;

in vec2 texCoord;
out vec4 fragColor;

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
    vec2 uv = 0.5 + (texCoord - 0.5) / (1.0 + 0.02 * Fuerza);
    vec3 col = texture(DiffuseSampler, clamp(uv, 0.001, 0.999)).rgb;
    col = mix(col, girarTono(col, Giro), Fuerza);
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
