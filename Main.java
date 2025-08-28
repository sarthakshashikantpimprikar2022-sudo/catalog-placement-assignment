import java.io.*;
import java.util.*;
import java.util.regex.*;
import java.math.BigInteger;

public class Main {

    // Simple container for a point (x, y)
    static class Point {
        int x;
        BigInteger y;
        Point(int x, BigInteger y) { this.x = x; this.y = y; }
    }

    // Exact rational fraction class
    static class Fraction {
        BigInteger num;
        BigInteger den; // always > 0

        Fraction(BigInteger n, BigInteger d) {
            if (d.signum() == 0) throw new ArithmeticException("Zero denominator");
            if (d.signum() < 0) { n = n.negate(); d = d.negate(); }
            BigInteger g = n.gcd(d);
            if (!g.equals(BigInteger.ONE)) { n = n.divide(g); d = d.divide(g); }
            this.num = n; this.den = d;
        }

        Fraction add(Fraction o) {
            BigInteger n = this.num.multiply(o.den).add(o.num.multiply(this.den));
            BigInteger d = this.den.multiply(o.den);
            return new Fraction(n, d);
        }
    }

    public static void main(String[] args) {
        try {
            // Default filename if none provided:
            String fileName = (args.length > 0) ? args[0] : "testcase1.json";
            String json = readAll(fileName);

            Integer k = parseIntByKey(json, "k");
            if (k == null) { System.err.println("JSON missing 'k'"); return; }

            List<Point> allPoints = parsePoints(json);
            if (allPoints.size() < k) {
                System.err.println("Not enough points in JSON compared to k");
                return;
            }

            // Deterministic selection: pick k points with smallest x
            allPoints.sort(Comparator.comparingInt(p -> p.x));
            List<Point> pts = allPoints.subList(0, k);

            Fraction c = lagrangeConstant(pts);

            // Print result: if integer -> integer; else reduced fraction
            if (c.den.equals(BigInteger.ONE)) {
                System.out.println(c.num.toString());
            } else {
                BigInteger[] qr = c.num.divideAndRemainder(c.den);
                if (qr[1].equals(BigInteger.ZERO)) {
                    System.out.println(qr[0].toString());
                } else {
                    // fallback: print reduced fraction
                    System.out.println(c.num.toString() + "/" + c.den.toString());
                }
            }
        } catch (FileNotFoundException fnf) {
            System.err.println("File not found. Make sure the JSON filename is correct in project files.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // ----------------- Helpers -----------------

    static String readAll(String path) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new FileReader(path))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        }
        return sb.toString();
    }

    // Find an integer value for key anywhere e.g. "k": 3
    static Integer parseIntByKey(String json, String key) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(\\d+)");
        Matcher m = p.matcher(json);
        if (m.find()) return Integer.parseInt(m.group(1));
        return null;
    }

    // Parse numeric keys: "2": { "base": "2", "value": "111" }.
    // More flexible: capture object body and find base/value inside.
    static List<Point> parsePoints(String json) {
        List<Point> list = new ArrayList<>();
        Pattern p = Pattern.compile("\"(\\d+)\"\\s*:\\s*\\{([^}]*)\\}", Pattern.DOTALL);
        Matcher m = p.matcher(json);
        while (m.find()) {
            int x = Integer.parseInt(m.group(1));
            String inner = m.group(2);

            // find base
            Pattern baseP = Pattern.compile("\"base\"\\s*:\\s*\"([^\"]+)\"");
            Pattern valP  = Pattern.compile("\"value\"\\s*:\\s*\"([^\"]+)\"");
            Matcher mb = baseP.matcher(inner);
            Matcher mv = valP.matcher(inner);
            if (mb.find() && mv.find()) {
                String baseStr = mb.group(1).trim();
                String valStr  = mv.group(1).trim();
                int base = Integer.parseInt(baseStr);
                // support up to base 36
                BigInteger y = new BigInteger(valStr, base);
                list.add(new Point(x, y));
            }
        }
        return list;
    }

    // Compute c = P(0) exactly using Lagrange:
    // c = sum_i ( y_i * product_{j != i} ( -x_j / (x_i - x_j) ) )
    static Fraction lagrangeConstant(List<Point> pts) {
        Fraction sum = new Fraction(BigInteger.ZERO, BigInteger.ONE);
        int k = pts.size();
        for (int i = 0; i < k; i++) {
            BigInteger num = BigInteger.ONE;
            BigInteger den = BigInteger.ONE;
            int xi = pts.get(i).x;
            for (int j = 0; j < k; j++) {
                if (i == j) continue;
                int xj = pts.get(j).x;
                num = num.multiply(BigInteger.valueOf(-xj));
                den = den.multiply(BigInteger.valueOf(xi - xj));
            }
            BigInteger termNum = pts.get(i).y.multiply(num);
            Fraction term = new Fraction(termNum, den);
            sum = sum.add(term);
        }
        return sum;
    }
}
