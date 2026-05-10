package dlha.algorithm;

/**
 * Classic O(n³) Hungarian Algorithm for minimum-cost bipartite matching.
 * Returns assignment[i] = j meaning row i is matched to column j.
 */
public class HungarianAlgorithm {

    public static int[] solve(double[][] costMatrix) {
        int n = costMatrix.length;
        if (n == 0) return new int[0];
        int m = costMatrix[0].length;
        int sz = Math.max(n, m);

        // Pad to square matrix
        double[][] c = new double[sz][sz];
        double bigVal = 0;
        for (double[] row : costMatrix)
            for (double v : row) if (v > bigVal) bigVal = v;
        bigVal = bigVal * 2 + 1e9;

        for (int i = 0; i < sz; i++)
            for (int j = 0; j < sz; j++)
                c[i][j] = (i < n && j < m) ? costMatrix[i][j] : bigVal;

        double[] u = new double[sz + 1];
        double[] v = new double[sz + 1];
        int[] p = new int[sz + 1];   // p[j] = row matched to col j
        int[] way = new int[sz + 1];

        for (int i = 1; i <= sz; i++) {
            p[0] = i;
            int j0 = 0;
            double[] minVal = new double[sz + 1];
            boolean[] used = new boolean[sz + 1];
            java.util.Arrays.fill(minVal, Double.MAX_VALUE);

            do {
                used[j0] = true;
                int i0 = p[j0], j1 = -1;
                double delta = Double.MAX_VALUE;
                for (int j = 1; j <= sz; j++) {
                    if (!used[j]) {
                        double cur = c[i0 - 1][j - 1] - u[i0] - v[j];
                        if (cur < minVal[j]) {
                            minVal[j] = cur;
                            way[j] = j0;
                        }
                        if (minVal[j] < delta) {
                            delta = minVal[j];
                            j1 = j;
                        }
                    }
                }
                for (int j = 0; j <= sz; j++) {
                    if (used[j]) {
                        u[p[j]] += delta;
                        v[j] -= delta;
                    } else {
                        minVal[j] -= delta;
                    }
                }
                j0 = j1;
            } while (p[j0] != 0);

            do {
                int j1 = way[j0];
                p[j0] = p[j1];
                j0 = j1;
            } while (j0 != 0);
        }

        int[] assignment = new int[n];
        java.util.Arrays.fill(assignment, -1);
        for (int j = 1; j <= sz; j++) {
            int row = p[j] - 1;
            int col = j - 1;
            if (row >= 0 && row < n && col < m) {
                if (costMatrix[row][col] < bigVal * 0.5) {
                    assignment[row] = col;
                }
            }
        }
        return assignment;
    }
}
