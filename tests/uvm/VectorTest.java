package uvm;

import uvm.TestSupport.TestDirectory;

/** Checks all three length-ten in-place negation demonstrations. */
public final class VectorTest {
    /** Keeps this executable test class static. */
    private VectorTest() {
    }

    /** Checks independently specified output values and the original address ranges. */
    public static void main(String[] args) throws Exception {
        try (TestDirectory files = new TestDirectory()) {
            VmTestSupport.example(files, "vector-positive.yaml", 100, -1, -2, -3, -4, -5, -6, -7, -8, -9, -10);
            VmTestSupport.example(files, "vector-mixed.yaml", 200, 0, 5, -17, 23, 0, -64, 1024, -3, 8, 0);
            VmTestSupport.example(files, "vector-boundaries.yaml", 300,
                -67108863, 67108863, -33554432, 33554432, -255, 256, -4096, 4097, 0, -1);
        }
        System.out.println("VectorTest: OK");
    }
}
