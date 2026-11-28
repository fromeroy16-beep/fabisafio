#version 150

// Código generado por Claude (Anthropic). Modo.x: 0 imagen, 1 imagen premultiplicada (la escena 3D), 2 fondo (mezcla de
// dos degradados), 3 destello redondo, 4 color sólido, 5 brillo (mezcla "pantalla"). Modo.y: máscara elíptica (el juego
// se ve alrededor). Modo.z: mezcla del fondo. Modo.w > 0: destello o color en mezcla "pantalla" (premultiplicado por ese factor). Rect: el cuadro de la cinemática en píxeles de pantalla.

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;
uniform vec4 Modo;
uniform vec4 Rect;

in vec2 uv;
in vec4 tinte;

out vec4 fragColor;

float mascara() {
    if (Modo.y < 0.5) {
        return 1.0;
    }
    vec2 p = (gl_FragCoord.xy - Rect.xy) / Rect.zw - 0.5;
    float d = length(p / vec2(0.64, 0.72));
    return 1.0 - clamp((d - 0.58) / 0.42, 0.0, 1.0);
}

void main() {
    float m = mascara();
    int modo = int(Modo.x + 0.5);
    if (modo == 0) {
        vec4 c = texture(Sampler0, uv) * tinte;
        fragColor = vec4(c.rgb, c.a * m);
    } else if (modo == 1) {
        fragColor = texture(Sampler0, uv) * (tinte.a * m);
    } else if (modo == 2) {
        vec3 c = mix(texture(Sampler0, uv).rgb, texture(Sampler1, uv).rgb, Modo.z);
        fragColor = vec4(c, tinte.a * m);
    } else if (modo == 3) {
        float d = length(uv * 2.0 - 1.0);
        if (d >= 1.0) {
            discard;
        }
        vec4 a = vec4(1.0, 1.0, 1.0, 1.0);
        vec4 b = vec4(tinte.rgb, 0.8);
        vec4 c = d < 0.25 ? mix(a, b, d / 0.25) : mix(b, vec4(tinte.rgb, 0.0), (d - 0.25) / 0.75);
        fragColor = vec4(c.rgb, c.a * tinte.a * m);
    } else if (modo == 4) {
        fragColor = vec4(tinte.rgb, tinte.a * m);
    } else {
        // 5: brillo en mezcla "pantalla" (solo suma luz, nunca oscurece)
        vec4 t = texture(Sampler0, uv);
        fragColor = vec4(t.rgb * t.a * tinte.a * m, 1.0);
    }
    if ((modo == 3 || modo == 4) && Modo.w > 0.0) {
        fragColor = vec4(fragColor.rgb * fragColor.a * Modo.w, 1.0);
    }
}
