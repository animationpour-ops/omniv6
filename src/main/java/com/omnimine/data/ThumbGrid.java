package com.omnimine.data;

import java.util.Arrays;

/**
 * Reduction d'une structure en une petite grille de cases (arithmetique pure, sans Minecraft). Une case de la grille
 * regroupe cell x cell x cell blocs reels ; on garde l'etat dominant. Une case n'est « visible » que si l'une de ses
 * six voisines est un vide relie a l'air libre : l'interieur ferme d'un batiment n'est pas dessine.
 */
public final class ThumbGrid {
    private static final int[] DX = {1, -1, 0, 0, 0, 0};
    private static final int[] DY = {0, 0, 1, -1, 0, 0};
    private static final int[] DZ = {0, 0, 0, 0, 1, -1};

    public final int gx;
    public final int gy;
    public final int gz;
    /** Cote d'une case, en blocs. */
    public final int cell;
    /** Par case : indice de l'etat dominant (a lire seulement si la case est visible). */
    public final int[] dominant;
    public final boolean[] visible;
    public final int visibleCount;

    private ThumbGrid(int gx, int gy, int gz, int cell, int[] dominant, boolean[] visible, int visibleCount) {
        this.gx = gx;
        this.gy = gy;
        this.gz = gz;
        this.cell = cell;
        this.dominant = dominant;
        this.visible = visible;
        this.visibleCount = visibleCount;
    }

    /**
     * @param n       nombre de blocs
     * @param xs      position x de chaque bloc, comptee depuis le coin minimal de la structure (idem ys, zs)
     * @param ids     indice d'etat de chaque bloc (&lt; 1 048 576)
     * @param weights poids de chaque etat (3 = bloc plein, 1 = autre) : les blocs pleins l'emportent dans une case
     * @param maxDim  nombre de cases par axe vise au depart
     * @param maxVisible nombre maximal de cases visibles : la taille de case grandit tant qu'on le depasse
     */
    public static ThumbGrid build(int n, int[] xs, int[] ys, int[] zs, int[] ids, int[] weights, int spanX, int spanY,
            int spanZ, int maxDim, int maxVisible) {
        int c = Math.max(1, (Math.max(spanX, Math.max(spanY, spanZ)) + maxDim - 1) / maxDim);
        ThumbGrid grid = reduce(n, xs, ys, zs, ids, weights, spanX, spanY, spanZ, c);
        for (int tries = 0; tries < 40 && grid.visibleCount > maxVisible; tries++) {
            c++;
            grid = reduce(n, xs, ys, zs, ids, weights, spanX, spanY, spanZ, c);
        }
        return grid;
    }

    private static ThumbGrid reduce(int n, int[] xs, int[] ys, int[] zs, int[] ids, int[] weights, int spanX,
            int spanY, int spanZ, int c) {
        int gx = (spanX + c - 1) / c;
        int gy = (spanY + c - 1) / c;
        int gz = (spanZ + c - 1) / c;
        int count = gx * gy * gz;
        int[] total = new int[count];
        int[] dominant = new int[count];
        int[] bestWeight = new int[count];
        Arrays.fill(dominant, -1);

        // etat dominant de chaque case : on trie les couples (case, etat) puis on compte les series
        long[] keys = new long[n];
        for (int i = 0; i < n; i++) {
            int index = ((ys[i] / c) * gz + (zs[i] / c)) * gx + (xs[i] / c);
            keys[i] = ((long) index << 20) | (long) ids[i];
            total[index]++;
        }
        Arrays.sort(keys);
        int start = 0;
        while (start < n) {
            int end = start + 1;
            while (end < n && keys[end] == keys[start]) {
                end++;
            }
            int index = (int) (keys[start] >> 20);
            int id = (int) (keys[start] & 0xFFFFFL);
            int weight = (end - start) * weights[id];
            if (weight > bestWeight[index]) {
                bestWeight[index] = weight;
                dominant[index] = id;
            }
            start = end;
        }

        // une case est pleine si au moins un sixieme de son volume est occupe (un mur, un sol ou un chemin d'un bloc
        // d'epaisseur reste visible meme quand une case regroupe plusieurs blocs)
        boolean[] solid = new boolean[count];
        long volume = (long) c * c * c;
        for (int k = 0; k < count; k++) {
            solid[k] = dominant[k] >= 0 && (long) total[k] * 6L >= volume;
        }

        // air exterieur : remplissage depuis le coin d'un cadre vide qui entoure la grille
        int px = gx + 2;
        int py = gy + 2;
        int pz = gz + 2;
        boolean[] outside = new boolean[px * py * pz];
        int[] stack = new int[px * py * pz];
        int top = 0;
        stack[top++] = 0;
        outside[0] = true;
        while (top > 0) {
            int cur = stack[--top];
            int x = cur % px;
            int rest = cur / px;
            int z = rest % pz;
            int y = rest / pz;
            for (int d = 0; d < 6; d++) {
                int nx = x + DX[d];
                int ny = y + DY[d];
                int nz = z + DZ[d];
                if (nx < 0 || ny < 0 || nz < 0 || nx >= px || ny >= py || nz >= pz) {
                    continue;
                }
                int ni = (ny * pz + nz) * px + nx;
                if (outside[ni]) {
                    continue;
                }
                if (nx >= 1 && nx <= gx && ny >= 1 && ny <= gy && nz >= 1 && nz <= gz
                        && solid[((ny - 1) * gz + (nz - 1)) * gx + (nx - 1)]) {
                    continue;
                }
                outside[ni] = true;
                stack[top++] = ni;
            }
        }

        // cases visibles : pleines, avec une voisine d'air exterieur
        boolean[] visible = new boolean[count];
        int visibleCount = 0;
        for (int y = 0; y < gy; y++) {
            for (int z = 0; z < gz; z++) {
                for (int x = 0; x < gx; x++) {
                    int index = (y * gz + z) * gx + x;
                    if (!solid[index]) {
                        continue;
                    }
                    for (int d = 0; d < 6; d++) {
                        int ni = ((y + 1 + DY[d]) * pz + (z + 1 + DZ[d])) * px + (x + 1 + DX[d]);
                        if (outside[ni]) {
                            visible[index] = true;
                            visibleCount++;
                            break;
                        }
                    }
                }
            }
        }
        return new ThumbGrid(gx, gy, gz, c, dominant, visible, visibleCount);
    }
}
