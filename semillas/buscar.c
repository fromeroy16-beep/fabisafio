// Busca semillas de 1.21.1 con un prado/llanura plana en el centro (0,0), sin árboles ni montes cerca.
// Uso: buscar <modo> <semilla_ini> <cuántas> <radioA> <radioB> [erosionMin*1000]
//      buscar mapa <semilla> <radio>
// modo 0: centro en llanura (plains / sunflower_plains); modo 1: centro en prado (meadow)
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <math.h>
#include <time.h>
#include "generator.h"
#include "finders.h"
#include "biomes.h"
#include "biomenoise.h"

static const int MC = MC_1_21_1;

static int esLlanura(int b) { return b == plains || b == sunflower_plains; }
static int esPrado(int b) { return b == meadow; }

// zona A (cercana): solo terreno abierto y sin árboles
static int okA(int modo, int b) {
    if (modo == 0) return esLlanura(b);
    return esPrado(b) || esLlanura(b);
}
// zona B (más lejos): nada de agua ni montes (los bosques se aceptan)
static int malB(int b) {
    if (isOceanic(b)) return 1;
    switch (b) {
    case river: case frozen_river: case beach: case stone_shore: case snowy_beach: case swamp: case mangrove_swamp:
    case jagged_peaks: case frozen_peaks: case stony_peaks: case snowy_slopes: case grove:
    case mountains: case wooded_mountains: case gravelly_mountains: case shattered_savanna: case shattered_savanna_plateau:
    case badlands: case eroded_badlands: case wooded_badlands_plateau: case badlands_plateau:
    case mushroom_fields: case jungle: case bamboo_jungle: case dark_forest:
        return 1;
    }
    return 0;
}

static int biomaEn(const Generator *g, int x, int z) { return getBiomeAt(g, 4, x >> 2, 16, z >> 2); }

typedef struct { int tipo; int dist; } Est;
static const Est ESTRUCTURAS[] = {
    { Village, 420 }, { Outpost, 420 }, { Mansion, 500 }, { Ruined_Portal, 260 }, { Ruined_Portal_N, 260 },
    { Monument, 300 }, { Trail_Ruins, 300 },
};

// ¿hay una estructura grande cerca del centro? devuelve su tipo o 0
static int estructuraCerca(Generator *g, uint64_t seed, int *tipoOut, int *dOut) {
    for (size_t k = 0; k < sizeof(ESTRUCTURAS) / sizeof(ESTRUCTURAS[0]); k++) {
        StructureConfig sc;
        if (!getStructureConfig(ESTRUCTURAS[k].tipo, MC, &sc)) continue;
        int tam = sc.regionSize * 16;
        int r0 = (int)floor(-1500.0 / tam), r1 = (int)floor(1500.0 / tam);
        for (int rx = r0; rx <= r1; rx++)
            for (int rz = r0; rz <= r1; rz++) {
                Pos p;
                if (!getStructurePos(ESTRUCTURAS[k].tipo, MC, seed, rx, rz, &p)) continue;
                double d = sqrt((double)p.x * p.x + (double)p.z * p.z);
                if (d > ESTRUCTURAS[k].dist) continue;
                if (isViableStructurePos(ESTRUCTURAS[k].tipo, g, p.x, p.z, 0)) {
                    *tipoOut = ESTRUCTURAS[k].tipo; *dOut = (int)d;
                    return 1;
                }
            }
    }
    return 0;
}

// erosión mínima y continentalidad mínima en el disco de radio R (muestras cada 16 bloques)
static void clima(const Generator *g, int R, double *eroMin, double *eroMax, double *conMin) {
    *eroMin = 9; *eroMax = -9; *conMin = 9;
    for (int x = -R; x <= R; x += 16)
        for (int z = -R; z <= R; z += 16) {
            if ((long)x * x + (long)z * z > (long)R * R) continue;
            int64_t np[6];
            sampleBiomeNoise(&g->bn, np, x >> 2, 16, z >> 2, 0, 0);
            double e = np[NP_EROSION] / 10000.0, c = np[NP_CONTINENTALNESS] / 10000.0;
            if (e < *eroMin) *eroMin = e;
            if (e > *eroMax) *eroMax = e;
            if (c < *conMin) *conMin = c;
        }
}

static int cuadricula(const Generator *g, int modo, int R, int paso, int bien(int, int), int *fx, int *fz, int *fb) {
    for (int x = -R; x <= R; x += paso)
        for (int z = -R; z <= R; z += paso) {
            if ((long)x * x + (long)z * z > (long)R * R) continue;
            int b = biomaEn(g, x, z);
            if (!bien(modo, b)) { *fx = x; *fz = z; *fb = b; return 0; }
        }
    return 1;
}
static int bienA(int modo, int b) { return okA(modo, b); }
static int bienB(int modo, int b) { (void)modo; return !malB(b); }

// radio hasta el que todo es llanura/prado (máx 800)
static int radioPuro(const Generator *g, int modo) {
    for (int R = 32; R <= 800; R += 16) {
        for (int a = 0; a < 360; a += 5) {
            int x = (int)lround(R * cos(a * M_PI / 180)), z = (int)lround(R * sin(a * M_PI / 180));
            if (!okA(modo, biomaEn(g, x, z))) return R - 16;
        }
    }
    return 800;
}

static void mapa(uint64_t seed, int R) {
    Generator g; setupGenerator(&g, MC, 0); applySeed(&g, DIM_OVERWORLD, seed);
    int paso = R / 40; if (paso < 8) paso = 8;
    printf("semilla %lld  (cada celda = %d bloques; centro = @)\n", (long long)seed, paso);
    for (int z = -R; z <= R; z += paso) {
        for (int x = -R; x <= R; x += paso) {
            int b = biomaEn(&g, x, z); char c = '?';
            if (x == 0 && z == 0) c = '@';
            else if (b == plains) c = '.';
            else if (b == sunflower_plains) c = ',';
            else if (b == meadow) c = 'm';
            else if (b == forest || b == flower_forest) c = 'f';
            else if (b == birch_forest || b == tall_birch_forest) c = 'b';
            else if (b == taiga || b == snowy_taiga) c = 't';
            else if (b == river || b == frozen_river) c = '~';
            else if (isOceanic(b)) c = 'O';
            else if (b == beach || b == stone_shore) c = 's';
            else if (b == desert) c = 'd';
            else if (b == savanna) c = 'v';
            else if (b == swamp || b == mangrove_swamp) c = 'p';
            else if (malB(b)) c = 'M';
            else if (b == cherry_grove) c = 'c';
            else c = '+';
            putchar(c);
        }
        putchar('\n');
    }
}

int main(int argc, char **argv) {
    if (argc >= 4 && !strcmp(argv[1], "mapa")) { mapa(strtoull(argv[2], 0, 10), atoi(argv[3])); return 0; }
    if (argc < 6) { fprintf(stderr, "uso: buscar <modo> <ini> <n> <A> <B> [ero*1000]\n"); return 1; }
    int modo = atoi(argv[1]);
    uint64_t ini = strtoull(argv[2], 0, 10), n = strtoull(argv[3], 0, 10);
    int A = atoi(argv[4]), B = atoi(argv[5]);
    double eroMinPedida = argc > 6 ? atoi(argv[6]) / 1000.0 : 0.05;
    double limiteS = argc > 7 ? atof(argv[7]) : 1e9;
    struct timespec t0; clock_gettime(CLOCK_MONOTONIC, &t0);
    uint64_t hechas = 0;
    Generator g; setupGenerator(&g, MC, 0);
    long pasa0 = 0, pasaA = 0, pasaB = 0, pasaC = 0, pasaE = 0;
    for (uint64_t i = 0; i < n; i++) {
        if ((i & 0xFFFF) == 0xFFFF) {
            struct timespec t1; clock_gettime(CLOCK_MONOTONIC, &t1);
            if ((t1.tv_sec - t0.tv_sec) + (t1.tv_nsec - t0.tv_nsec) / 1e9 > limiteS) break;
            if ((i & 0xFFFFF) == 0xFFFFF)
                fprintf(stderr, "... %llu semillas  centro:%ld A:%ld B:%ld clima:%ld estructuras:%ld\n", (unsigned long long)i, pasa0, pasaA, pasaB, pasaC, pasaE);
        }
        hechas = i + 1;
        uint64_t seed = ini + i;
        applySeed(&g, DIM_OVERWORLD, seed);
        int b0 = biomaEn(&g, 0, 0);
        if (!(modo == 0 ? esLlanura(b0) : esPrado(b0))) continue;
        pasa0++;
        // vistazo rápido: 16 puntos a 100, 200 y A
        int rapido = 1;
        for (int k = 0; k < 16 && rapido; k++) {
            double a = k * M_PI / 8;
            int rs[3] = { 100, 200, A };
            for (int j = 0; j < 3; j++)
                if (!okA(modo, biomaEn(&g, (int)lround(rs[j] * cos(a)), (int)lround(rs[j] * sin(a))))) { rapido = 0; break; }
        }
        if (!rapido) continue;
        int fx, fz, fb;
        if (!cuadricula(&g, modo, A, 16, bienA, &fx, &fz, &fb)) continue;
        pasaA++;
        if (!cuadricula(&g, modo, B, 32, bienB, &fx, &fz, &fb)) continue;
        pasaB++;
        double e0, e1, c0;
        clima(&g, A < 260 ? A : 260, &e0, &e1, &c0);
        if (e0 < eroMinPedida || c0 < -0.05) continue;
        pasaC++;
        int t, d;
        if (estructuraCerca(&g, seed, &t, &d)) continue;
        pasaE++;
        int pr = radioPuro(&g, modo);
        printf("SEMILLA %lld  puro=%d  erosion[%.2f,%.2f]  cont>=%.2f\n", (long long)seed, pr, e0, e1, c0);
        fflush(stdout);
    }
    fprintf(stderr, "FIN %llu semillas  centro:%ld  A:%ld  B:%ld  clima:%ld  estructuras:%ld\n", (unsigned long long)hechas, pasa0, pasaA, pasaB, pasaC, pasaE);
    return 0;
}
