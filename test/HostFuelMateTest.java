import com.pmdeveloper.fuelmate.FuelCore;
import com.pmdeveloper.fuelmate.OoxmlWriter;
import java.io.File;
import java.util.*;

public class HostFuelMateTest {
    public static void main(String[] args) throws Exception {
        // 1. km/L, cost/km & oil reminder math
        List<FuelCore.FillEntry> list = Arrays.asList(
            new FuelCore.FillEntry(10000, 30.0, 1100, false, "01/12"),
            new FuelCore.FillEntry(10600, 40.0, 1500, false, "10/12") // 600 km / 40L = 15 km/L, 1500/600 = 2.5/km
        );
        FuelCore.Summary sum = FuelCore.compute(list, 5000, 10000);
        assert Math.abs(sum.totalDistanceKm - 600.0) < 0.01 : "Distance mismatch";
        assert Math.abs(sum.avgEfficiency - 15.0) < 0.01 : "km/L mismatch: " + sum.avgEfficiency;
        assert Math.abs(sum.costPerKm - 2.5) < 0.01 : "THB/km mismatch: " + sum.costPerKm;
        assert Math.abs(sum.oilRemainingKm - 4400.0) < 0.01 : "Oil remaining mismatch: " + sum.oilRemainingKm;

        // 2. FuelMate .xlsx log export
        File out = File.createTempFile("fuelmate_", ".xlsx");
        OoxmlWriter.writeWorkbook(out, "FuelLog", Arrays.asList(
            Arrays.asList("Date", "Odo", "Liters"),
            Arrays.asList("10/12", "10600", "40.0")
        ));
        assert out.exists() && out.length() > 750 : "XLSX failed";
        out.delete();

        System.out.println("HostFuelMateTest: ALL 2 TESTS PASSED");
    }
}
