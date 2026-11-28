#version 150

// Pilar de Misiones: todo lo que se dibuja con color propio, según Modo:
//   0 = la rueda de 8 ranuras (en el suelo, 8 bloques de radio)
//   1 = la esfera de luz sobre el pilar (cuadro que mira a la cámara)
//   2 = el aro pequeño de 8 colores que queda alrededor del pilar
//   3 = la onda de colores que se expande al final
//   4 = una chispa (punto de luz suave, del color del vértice)
// uv: coordenadas locales. En 0, 2 y 3 la unidad es el radio de la rueda (1 = 8 bloques) y uv.x va hacia el frente del pilar,
// uv.y hacia la derecha de quien mira el pilar de frente. En 1 y 4, el cuadro va de -1 a 1.

in vec2 uv;
in vec4 col;

uniform float Tiempo;
uniform float Modo;
// x = brillo de la rueda (0 oscuro, 1 pleno), y = transparencia, z = cuánto se ha abierto (0 a 1), w = sin usar
uniform vec4 Rueda;
// x = radio de la onda (en radios de rueda), y = su transparencia, z = transparencia del aro pequeño
uniform vec4 Aux;
// cuánto queda de cada ranura (1 = entera, 0 = apagada): ranuras 0-3 y 4-7
uniform vec4 Vivas0;
uniform vec4 Vivas1;

out vec4 fragColor;

const float TAU = 6.2831853;
const float RADIO = 8.0;          // bloques que mide el radio de la rueda
const float ARO = 1.3;            // radio del aro pequeño, en bloques

// verde, amarillo, naranja, rojo, magenta, violeta, azul, cian (de la derecha del frente hacia la izquierda)
const vec3 PAL[8] = vec3[8](
    vec3(0.18, 0.78, 0.18),
    vec3(0.90, 0.80, 0.14),
    vec3(0.92, 0.46, 0.08),
    vec3(0.88, 0.12, 0.20),
    vec3(0.85, 0.16, 0.66),
    vec3(0.52, 0.20, 0.94),
    vec3(0.14, 0.27, 0.92),
    vec3(0.12, 0.76, 0.76)
);
// el tono claro de las venas de cada ranura
const vec3 VENA[8] = vec3[8](
    vec3(0.78, 1.00, 0.72),
    vec3(1.00, 1.00, 0.70),
    vec3(1.00, 0.84, 0.55),
    vec3(1.00, 0.62, 0.62),
    vec3(1.00, 0.72, 0.94),
    vec3(0.86, 0.74, 1.00),
    vec3(0.66, 0.78, 1.00),
    vec3(0.72, 1.00, 1.00)
);

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + vec2(1.0, 0.0));
    float c = hash(i + vec2(0.0, 1.0));
    float d = hash(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float s = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        s += a * noise(p);
        p = p * 2.03 + vec2(17.1, 9.7);
        a *= 0.5;
    }
    return s;
}

vec3 hsv(float h, float s, float v) {
    vec3 k = abs(fract(vec3(h) + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0;
    return v * mix(vec3(1.0), clamp(k, 0.0, 1.0), s);
}

// el color del borde según hacia dónde mira: azul al frente, verde-cian a la derecha, dorado al fondo, magenta a la izquierda
vec3 colorBorde(float ang) {
    return hsv(0.66 - 1.08 * ang / TAU, 0.78, 1.0);
}

float viva(int i) {
    return i < 4 ? Vivas0[i] : Vivas1[i - 4];
}

void main() {
    float r = length(uv);
    float ang = mod(atan(uv.y, uv.x), TAU);

    // ------------------------------------------------------------------------------------------ esfera de luz
    if (Modo > 0.5 && Modo < 1.5) {
        if (r > 1.0) {
            discard;
        }
        float a2 = atan(uv.y, uv.x);
        float nucleo = exp(-r * r * 20.0);
        float halo = exp(-r * 3.2) * 0.62;
        float rayos = pow(max(0.0, cos(a2 * 5.0 + Tiempo * 0.9)), 8.0) * exp(-r * 4.2) * 0.55;
        // el borde del resplandor sale de colores (rosa, verde, cian), como en el original
        vec3 franja = hsv(a2 / TAU + 0.15 * sin(Tiempo * 1.3) + 0.5, 0.75, 1.0);
        float borde = smoothstep(0.10, 0.45, r) * exp(-r * 2.4);
        vec3 c = vec3(1.0) * (nucleo + halo * 0.9) + franja * (borde * 0.9 + rayos * 0.6);
        float a = clamp(nucleo * 1.4 + halo + rayos + borde * 0.55, 0.0, 1.0) * (1.0 - smoothstep(0.80, 1.0, r)) * col.a;
        fragColor = vec4(min(c, vec3(1.0)), a);
        return;
    }

    // ------------------------------------------------------------------------------------------ aro pequeño
    if (Modo > 1.5 && Modo < 2.5) {
        float rb = r * RADIO;
        float t = ang / TAU * 8.0;
        int sec = int(floor(t)) & 7;
        float dentro = fract(t);
        float hueco = smoothstep(0.0, 0.05, dentro) * smoothstep(0.0, 0.05, 1.0 - dentro);
        float banda = 1.0 - smoothstep(0.10, 0.17, abs(rb - ARO));
        float brillo = exp(-abs(rb - ARO) * 5.0) * 0.35;
        float aparece = smoothstep(0.30, 0.0, viva(sec));
        float a = (banda * hueco + brillo) * aparece * Aux.z * col.a;
        if (a < 0.002) {
            discard;
        }
        vec3 c = mix(PAL[sec], vec3(1.0), 0.25) * 1.15;
        fragColor = vec4(min(c, vec3(1.0)), clamp(a, 0.0, 1.0));
        return;
    }

    // ------------------------------------------------------------------------------------------ onda final
    if (Modo > 2.5 && Modo < 3.5) {
        float d = r - Aux.x;
        float fino = exp(-d * d / (2.0 * 0.014 * 0.014));
        float suave = exp(-d * d / (2.0 * 0.055 * 0.055));
        vec3 c = mix(colorBorde(ang), vec3(1.0), 0.35) * (0.55 + 0.9 * fino);
        float a = (fino * 0.95 + suave * 0.55) * Aux.y * col.a;
        if (a < 0.002) {
            discard;
        }
        fragColor = vec4(min(c, vec3(1.0)), clamp(a, 0.0, 1.0));
        return;
    }

    // ------------------------------------------------------------------------------------------ chispa
    if (Modo > 3.5 && Modo < 4.5) {
        if (r > 1.0) {
            discard;
        }
        float nucleo = exp(-r * r * 11.0);
        float halo = exp(-r * 3.0) * 0.5;
        float a = clamp(nucleo + halo, 0.0, 1.0) * (1.0 - smoothstep(0.7, 1.0, r)) * col.a;
        vec3 c = mix(col.rgb, vec3(1.0), nucleo * 0.7);
        fragColor = vec4(c, a);
        return;
    }

    // ------------------------------------------------------------------------------------------ estrella grande (cruz)
    if (Modo > 4.5) {
        vec2 q = uv;
        float d = length(q);
        float nucleo = exp(-d * d * 70.0);
        float halo = exp(-d * 8.0) * 0.30;
        float cruz = exp(-abs(q.x) * 70.0) * exp(-abs(q.y) * 3.4) + exp(-abs(q.y) * 70.0) * exp(-abs(q.x) * 3.4);
        float borde = 1.0 - smoothstep(0.80, 1.0, max(abs(q.x), abs(q.y)));
        float a = clamp(nucleo + halo + cruz * 0.85, 0.0, 1.0) * borde * col.a;
        fragColor = vec4(mix(col.rgb, vec3(1.0), nucleo * 0.8), a);
        return;
    }

    // ------------------------------------------------------------------------------------------ la rueda
    float prog = Rueda.z;
    if (r > 1.16 * prog) {
        discard;
    }

    float N = 8.0;
    float t = ang / TAU * N;
    int sec = int(floor(t)) & 7;
    float dentro = fract(t);
    float v = viva(sec);
    float brillo = Rueda.x;

    // distancia (en bloques) a la división más cercana: líneas negras de unos 0,3 bloques de ancho
    float dAng = min(dentro, 1.0 - dentro) * (TAU / N);
    float dBloques = r * RADIO * sin(min(dAng, 1.5));
    int vecina = dentro < 0.5 ? (sec + 7) & 7 : (sec + 1) & 7;
    float alcanceLinea = max(v, viva(vecina));
    float linea = (1.0 - smoothstep(0.13, 0.19, dBloques)) * step(r, alcanceLinea * 1.0) * step(0.02, alcanceLinea);

    // borde: aro de color y su resplandor, que solo está donde la ranura sigue entera
    vec3 cb = colorBorde(ang);
    float rimVive = smoothstep(0.55, 1.0, v);
    float aro = smoothstep(0.955, 0.985, r) * (1.0 - smoothstep(0.995, 1.012, r));
    float halo = exp(-max(r - 1.0, 0.0) * 16.0) * step(1.0, r) * 0.95;
    float interior = exp(-max(1.0 - r, 0.0) * 22.0) * step(r, 1.0) * 0.55;
    float rimA = clamp(aro * 0.95 + halo + interior, 0.0, 1.0) * rimVive * Rueda.y;

    vec3 c = vec3(0.0);
    float a = 0.0;
    if (r <= v + 0.004 && v > 0.003) {
        // relleno: plasma con venas, que se vuelve color liso al apagarse
        vec3 base = PAL[sec];
        vec2 p = uv * 2.5 + vec2(Tiempo * 0.05, -Tiempo * 0.04);
        vec2 q = vec2(fbm(p + Tiempo * 0.10), fbm(p + vec2(5.2, 1.3) - Tiempo * 0.08));
        float n = fbm(p + 2.4 * q + Tiempo * 0.05);
        float vena = 1.0 - abs(2.0 * fbm(p * 1.5 + 3.2 * q - Tiempo * 0.07) - 1.0);
        vena = pow(clamp(vena, 0.0, 1.0), 4.5);
        vec3 plasma = base * mix(0.22, 1.0, brillo) * (0.55 + 0.9 * n)
                    + VENA[sec] * vena * (0.45 + 0.75 * brillo)
                    + VENA[sec] * smoothstep(0.62, 0.95, n) * 0.28 * brillo;
        float liso = 1.0 - smoothstep(0.55, 0.92, v);
        vec3 plano = base * 1.12;
        c = mix(plasma, plano, liso);
        // se aclara un poco hacia el centro
        c *= 0.86 + 0.20 * (1.0 - r);
        a = mix(Rueda.y, 1.0, liso);
        // orilla de lo que se está apagando: un filo apenas más claro
        float filo = smoothstep(v - 0.012, v, r) * step(v, 0.995);
        c = mix(c, min(plano * 1.25 + 0.1, vec3(1.0)), filo * 0.6);
        a = mix(a, 1.0, filo);
    }

    // el círculo oscuro de junto al pilar: de su orilla nacen las ranuras
    float rBl = r * RADIO;
    float hueco0 = 1.0 - smoothstep(1.25, 1.5, rBl);
    c = mix(c, vec3(0.0), hueco0 * 0.96);
    a = max(a, hueco0 * 0.96);

    // la línea negra va por encima del relleno
    float aLinea = linea * mix(0.97, 1.0, step(0.0, 1.0));
    c = mix(c, vec3(0.0), aLinea);
    a = max(a, aLinea * 0.97);

    // el borde se mezcla encima (fuera del relleno es luz pura, sin oscurecer lo de atrás)
    vec3 cr = min(cb * 1.25, vec3(1.0));
    c = a < 0.01 ? cr : mix(c, cr, clamp(rimA / max(a, rimA), 0.0, 1.0));
    a = max(a, rimA);

    if (a < 0.002) {
        discard;
    }
    fragColor = vec4(min(c, vec3(1.0)), clamp(a, 0.0, 1.0) * col.a);
}
