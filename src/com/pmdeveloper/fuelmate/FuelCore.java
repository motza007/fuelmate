package com.pmdeveloper.fuelmate;

import java.util.*;

public final class FuelCore {
    private FuelCore() {}

    public static final class FillEntry {
        public final double odoKm;
        public final double litersOrKwh;
        public final double totalCost;
        public final boolean isEv;
        public final String dateLabel;

        public FillEntry(double odoKm, double litersOrKwh, double totalCost, boolean isEv, String dateLabel) {
            this.odoKm = odoKm; this.litersOrKwh = litersOrKwh; this.totalCost = totalCost;
            this.isEv = isEv; this.dateLabel = dateLabel;
        }
    }

    public static final class Summary {
        public final double totalDistanceKm;
        public final double avgEfficiency; // km/L or km/kWh
        public final double costPerKm;
        public final double lastLegEfficiency;
        public final double oilRemainingKm;

        public Summary(double totalDistanceKm, double avgEfficiency, double costPerKm, double lastLegEfficiency, double oilRemainingKm) {
            this.totalDistanceKm = totalDistanceKm; this.avgEfficiency = avgEfficiency;
            this.costPerKm = costPerKm; this.lastLegEfficiency = lastLegEfficiency; this.oilRemainingKm = oilRemainingKm;
        }
    }

    public static Summary compute(List<FillEntry> entries, double lastOilOdoKm, double oilIntervalKm) {
        if (entries == null || entries.size() < 2) {
            double latestOdo = (entries != null && !entries.isEmpty()) ? entries.get(entries.size() - 1).odoKm : lastOilOdoKm;
            double rem = Math.max(0.0, (lastOilOdoKm + oilIntervalKm) - latestOdo);
            return new Summary(0.0, 0.0, 0.0, 0.0, rem);
        }
        List<FillEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingDouble(a -> a.odoKm));

        double distTotal = Math.max(0.0, sorted.get(sorted.size() - 1).odoKm - sorted.get(0).odoKm);
        double fuelSum = 0.0, costSum = 0.0;
        for (int i = 1; i < sorted.size(); i++) {
            fuelSum += Math.max(0.0, sorted.get(i).litersOrKwh);
            costSum += Math.max(0.0, sorted.get(i).totalCost);
        }
        double avgEff = fuelSum > 0.01 ? distTotal / fuelSum : 0.0;
        double cpk = distTotal > 0.01 ? costSum / distTotal : 0.0;

        FillEntry prev = sorted.get(sorted.size() - 2);
        FillEntry last = sorted.get(sorted.size() - 1);
        double lastDist = Math.max(0.0, last.odoKm - prev.odoKm);
        double lastEff = last.litersOrKwh > 0.01 ? lastDist / last.litersOrKwh : 0.0;
        double oilRem = Math.max(0.0, (lastOilOdoKm + oilIntervalKm) - last.odoKm);
        return new Summary(distTotal, avgEff, cpk, lastEff, oilRem);
    }
}
