package src;

import org.json.JSONObject;
import java.io.File;
import java.io.FileReader;
import java.io.BufferedReader;
import java.math.BigInteger;
import java.util.*;

public class ShamirSecretSharing {

    static class Share {
        int x;
        BigInteger y;

        Share(int x, BigInteger y) {
            this.x = x;
            this.y = y;
        }
    }

    // Lagrange interpolation at x=0 (gives constant term)
    public static BigInteger lagrangeAtZero(List<Share> shares) {
        BigInteger result = BigInteger.ZERO;
        int k = shares.size();

        for (int i = 0; i < k; i++) {
            BigInteger xi = BigInteger.valueOf(shares.get(i).x);
            BigInteger yi = shares.get(i).y;

            // numerator and denominator for Lagrange basis polynomial
            BigInteger num = BigInteger.ONE;
            BigInteger den = BigInteger.ONE;

            for (int j = 0; j < k; j++) {
                if (i == j) continue;
                BigInteger xj = BigInteger.valueOf(shares.get(j).x);

                num = num.multiply(xj.negate()); // (0 - xj)
                den = den.multiply(xi.subtract(xj)); // (xi - xj)
            }

            // yi * (num / den)
            BigInteger term = yi.multiply(num).divide(den);
            result = result.add(term);
        }
        return result;
    }

    // Evaluate polynomial at x, given shares used for interpolation
    public static BigInteger evaluatePolynomial(List<Share> basis, int x) {
        BigInteger result = BigInteger.ZERO;
        int k = basis.size();

        for (int i = 0; i < k; i++) {
            BigInteger xi = BigInteger.valueOf(basis.get(i).x);
            BigInteger yi = basis.get(i).y;

            BigInteger num = BigInteger.ONE;
            BigInteger den = BigInteger.ONE;

            for (int j = 0; j < k; j++) {
                if (i == j) continue;
                BigInteger xj = BigInteger.valueOf(basis.get(j).x);

                num = num.multiply(BigInteger.valueOf(x).subtract(xj));
                den = den.multiply(xi.subtract(xj));
            }

            BigInteger term = yi.multiply(num).divide(den);
            result = result.add(term);
        }
        return result;
    }

    // Generate all combinations of size k
    public static void generateCombinations(List<Share> allShares, int k, int start,
                                            List<Share> current, List<List<Share>> result) {
        if (current.size() == k) {
            result.add(new ArrayList<>(current));
            return;
        }
        for (int i = start; i < allShares.size(); i++) {
            current.add(allShares.get(i));
            generateCombinations(allShares, k, i + 1, current, result);
            current.remove(current.size() - 1);
        }
    }

    public static void main(String[] args) throws Exception {
        // Read JSON file
        BufferedReader br = new BufferedReader(new FileReader(new File("C:\\Users\\DELL\\Desktop\\Hashira\\lib\\testcase1.json")));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = br.readLine()) != null) sb.append(line);
        br.close();

        JSONObject json = new JSONObject(sb.toString());
        JSONObject keys = json.getJSONObject("keys");
        int n = keys.getInt("n");
        int k = keys.getInt("k");

        // Parse shares
        List<Share> shares = new ArrayList<>();
        for (String key : json.keySet()) {
            if (key.equals("keys")) continue;
            JSONObject obj = json.getJSONObject(key);
            int base = obj.getInt("base");
            String value = obj.getString("value");

            BigInteger y = new BigInteger(value, base);
            int x = Integer.parseInt(key);
            shares.add(new Share(x, y));
        }

        // Try all combinations of k shares
        List<List<Share>> combinations = new ArrayList<>();
        generateCombinations(shares, k, 0, new ArrayList<>(), combinations);

        BigInteger secret = null;
        List<Integer> invalidShares = new ArrayList<>();
        int maxValid = -1;

        for (List<Share> combo : combinations) {
            BigInteger candidateSecret = lagrangeAtZero(combo);

            // Validate against all shares
            List<Integer> invalid = new ArrayList<>();
            for (Share s : shares) {
                BigInteger expected = evaluatePolynomial(combo, s.x);
                if (!expected.equals(s.y)) {
                    invalid.add(s.x);
                }
            }

            int validCount = n - invalid.size();
            if (validCount > maxValid) {
                maxValid = validCount;
                secret = candidateSecret;
                invalidShares = invalid;
            }
        }

        System.out.println("Secret (constant term c): " + secret);
        System.out.println("Invalid shares: " + invalidShares);
    }
}
