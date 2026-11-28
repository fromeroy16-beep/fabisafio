#version 150

// Código generado por Claude (Anthropic). Igual que MeshLambertMaterial / MeshBasicMaterial de three.js r160 (luces
// físicas, color lineal y salida sRGB), para que la cinemática se vea como en el visor.

uniform sampler2D Sampler0;
uniform sampler2D Sampler1;

// Mat0: color (lineal) y opacidad; Mat1: emisión (lineal, ya por intensidad) y alphaTest
// Mat2: tipo (0 básico, 1 lambert, 2 línea), lado (0 frente, 1 atrás, 2 ambos), hay mapa, hay mapa de emisión
// Mat3: mapa sRGB, mapa volteado, emisión sRGB, emisión volteada
uniform vec4 Mat0;
uniform vec4 Mat1;
uniform vec4 Mat2;
uniform vec4 Mat3;
uniform vec4 Uv0;
uniform vec4 Uv1;
uniform vec4 Ue0;
uniform vec4 Ue1;
uniform vec4 Clip;
uniform vec4 Amb;
uniform vec4 HemiC;
uniform vec4 HemiG;
uniform vec4 HemiD;
uniform vec4 Dir0;
uniform vec4 DirC0;
uniform vec4 Dir1;
uniform vec4 DirC1;
uniform vec4 Dir2;
uniform vec4 DirC2;
uniform vec4 Pt0;
uniform vec4 PtC0;
uniform vec4 Pt1;
uniform vec4 PtC1;
uniform vec4 Pt2;
uniform vec4 PtC2;
uniform vec4 Pt3;
uniform vec4 PtC3;
uniform vec4 Pt4;
uniform vec4 PtC4;
uniform vec4 Pt5;
uniform vec4 PtC5;
uniform vec4 Pt6;
uniform vec4 PtC6;
uniform vec4 Pt7;
uniform vec4 PtC7;
uniform vec4 SpP;
uniform vec4 SpC;
uniform vec4 SpD;
uniform vec4 SpE;

in vec3 mundo;
in vec2 uv;
in vec4 tinte;
in vec3 normal;

out vec4 fragColor;

vec3 aLineal(vec3 c) {
    return mix(pow(c * 0.9478672986 + vec3(0.0521327014), vec3(2.4)), c * 0.0773993808, vec3(lessThanEqual(c, vec3(0.04045))));
}

vec3 aSrgb(vec3 c) {
    return mix(pow(c, vec3(0.41666)) * 1.055 - vec3(0.055), c * 12.92, vec3(lessThanEqual(c, vec3(0.0031308))));
}

vec2 transformar(vec4 a, vec4 b, float voltear) {
    vec2 p = vec2(a.x * uv.x + a.z * uv.y + b.x, a.y * uv.x + a.w * uv.y + b.y);
    return voltear > 0.5 ? vec2(p.x, 1.0 - p.y) : p;
}

float caida(float d, float corte, float decae) {
    float f = 1.0 / max(pow(d, decae), 0.01);
    if (corte > 0.0) {
        float q = clamp(1.0 - pow(d / corte, 4.0), 0.0, 1.0);
        f *= q * q;
    }
    return f;
}

vec3 punto(vec4 p, vec4 c, vec3 n) {
    if (c.x + c.y + c.z <= 0.0) {
        return vec3(0.0);
    }
    vec3 l = p.xyz - mundo;
    float d = length(l);
    l /= max(d, 1e-5);
    return max(dot(n, l), 0.0) * c.rgb * caida(d, p.w, c.w);
}

vec3 direccional(vec4 d, vec4 c, vec3 n) {
    return max(dot(n, d.xyz), 0.0) * c.rgb;
}

void main() {
    if (Clip.w != 0.0 || Clip.x != 0.0 || Clip.y != 0.0 || Clip.z != 0.0) {
        if (dot(Clip.xyz, mundo) + Clip.w < 0.0) {
            discard;
        }
    }
    vec4 dif = vec4(Mat0.rgb, Mat0.a) * vec4(tinte.rgb, 1.0);
    if (Mat2.z > 0.5) {
        vec4 tx = texture(Sampler0, transformar(Uv0, Uv1, Mat3.y));
        if (Mat3.x > 0.5) {
            tx.rgb = aLineal(tx.rgb);
        }
        dif *= tx;
    }
    if (dif.a < Mat1.a) {
        discard;
    }
    vec3 sale = dif.rgb;
    if (Mat2.x > 0.5 && Mat2.x < 1.5) {
        vec3 n = normalize(normal);
        if (!gl_FrontFacing) {
            n = -n;
        }
        vec3 directa = direccional(Dir0, DirC0, n) + direccional(Dir1, DirC1, n) + direccional(Dir2, DirC2, n);
        directa += punto(Pt0, PtC0, n) + punto(Pt1, PtC1, n) + punto(Pt2, PtC2, n) + punto(Pt3, PtC3, n);
        directa += punto(Pt4, PtC4, n) + punto(Pt5, PtC5, n) + punto(Pt6, PtC6, n) + punto(Pt7, PtC7, n);
        if (SpC.r + SpC.g + SpC.b > 0.0) {
            vec3 l = SpP.xyz - mundo;
            float d = length(l);
            l /= max(d, 1e-5);
            float cono = smoothstep(SpD.w, SpE.x, dot(l, SpD.xyz));
            directa += max(dot(n, l), 0.0) * SpC.rgb * cono * caida(d, SpP.w, SpC.w);
        }
        vec3 indirecta = Amb.rgb + mix(HemiG.rgb, HemiC.rgb, dot(n, HemiD.xyz) * 0.5 + 0.5);
        vec3 emision = Mat1.rgb;
        if (Mat2.w > 0.5) {
            vec3 e = texture(Sampler1, transformar(Ue0, Ue1, Mat3.w)).rgb;
            emision *= Mat3.z > 0.5 ? aLineal(e) : e;
        }
        sale = (directa + indirecta) * dif.rgb * 0.3183098862 + emision;
    }
    fragColor = vec4(aSrgb(clamp(sale, 0.0, 1.0)), clamp(dif.a, 0.0, 1.0));
}
