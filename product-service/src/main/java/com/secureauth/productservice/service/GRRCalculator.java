package com.secureauth.productservice.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;

@Slf4j
@Service
public class GRRCalculator {

    // K1 constants based on number of trials
    private static final Map<Integer, Double> K1_TABLE = Map.of(
            2, 0.8865,
            3, 0.5907
    );

    // K2 constants based on number of appraisers
    private static final Map<Integer, Double> K2_TABLE = Map.of(
            2, 0.7087,
            3, 0.5236
    );

    // K3 constants based on number of parts
    private static final Map<Integer, Double> K3_TABLE = Map.of(
            2, 0.7087,
            3, 0.5236,
            4, 0.4464,
            5, 0.4032,
            6, 0.3745,
            7, 0.3534,
            8, 0.3378,
            9, 0.3247,
            10, 0.3145
    );

    /**
     * Calculate GRR results from measurement data
     * Uses AIAG (Automotive Industry Action Group) method - exact formulas from standard
     */
    public Map<String, Object> calculateGRR(
            Map<String, Map<String, Map<String, Double>>> measurementData,
            int numAppraisers,
            int numParts,
            int numTrials,
            double tolerance) {

        try {
            // Convert measurement data to 3D array
            double[][][] data = convertTo3DArray(measurementData, numAppraisers, numParts, numTrials);

            // Calculate appraiser averages per part (Xa, Xb, Xc)
            double[][] appraiserPartAverages = calculateAppraiserPartAverages(data, numAppraisers, numParts, numTrials);

            // Calculate appraiser overall averages (Xa=, Xb=, Xc=)
            double[] appraiserOverallAverages = calculateAppraiserOverallAverages(appraiserPartAverages, numAppraisers, numParts);

            // Calculate appraiser ranges per part (ra, rb, rc)
            double[][] appraiserPartRanges = calculateAppraiserPartRanges(data, numAppraisers, numParts, numTrials);

            // Calculate overall appraiser ranges (ra=, rb=, rc=)
            double[] appraiserOverallRanges = calculateAppraiserOverallRanges(appraiserPartRanges, numAppraisers, numParts);

            // Calculate average range (R) - average of all appraiser ranges
            double averageRange = Arrays.stream(appraiserOverallRanges).average().orElse(0.0);

            // Calculate part averages across all appraisers and trials
            double[] partAverages = calculatePartAverages(data, numAppraisers, numParts, numTrials);

            // Calculate range of part averages (Rp)
            double rangeOfPartAverages = calculateRangeOfPartAverages(partAverages);

            // Calculate XDIFF (difference between max and min appraiser overall averages)
            double xDiff = calculateXDiff(appraiserOverallAverages);

            // Get K constants
            double k1 = K1_TABLE.getOrDefault(numTrials, 0.5907);
            double k2 = K2_TABLE.getOrDefault(numAppraisers, 0.5236);
            double k3 = K3_TABLE.getOrDefault(numParts, 0.3145);

            // Calculate EV (Equipment Variation) = R x K1
            double ev = averageRange * k1;

            // Calculate AV (Appraiser Variation) = {(XDIFF x K2)² - (EV²/nr)}^(1/2)
            // where nr = numParts x numTrials
            double nr = numParts * numTrials;
            double avSquared = Math.pow(xDiff * k2, 2) - (Math.pow(ev, 2) / nr);
            double av = Math.max(0, Math.sqrt(avSquared));

            // Calculate GRR (Repeatability & Reproducibility) = {(EV² + AV²)}^(1/2)
            double grr = Math.sqrt(Math.pow(ev, 2) + Math.pow(av, 2));

            // Calculate PV (Part Variation) = Rp x K3
            double pv = rangeOfPartAverages * k3;

            // Calculate TV (Total Variation) = {(GRR² + PV²)}^(1/2)
            double tv = Math.sqrt(Math.pow(grr, 2) + Math.pow(pv, 2));

            // Calculate percentages
            double percentEV = (tv > 0) ? (ev / tv) * 100 : 0;
            double percentAV = (tv > 0) ? (av / tv) * 100 : 0;
            double percentGRR = (tv > 0) ? (grr / tv) * 100 : 0;
            double percentPV = (tv > 0) ? (pv / tv) * 100 : 0;

            // Calculate ndc (Number of Distinct Categories) = 1.41(PV/GRR)
            double ndc = (grr > 0) ? 1.41 * (pv / grr) : 0;
            int ndcInt = (int) Math.round(ndc);

            // Determine status
            String status = determineStatus(percentGRR);

            // Calculate overall average
            double overallAverage = calculateOverallAverage(data, numAppraisers, numParts, numTrials);

            // Prepare comprehensive results
            Map<String, Object> results = new HashMap<>();
            results.put("equipmentVariation", round(ev, 5));
            results.put("appraiserVariation", round(av, 5));
            results.put("grrValue", round(grr, 5));
            results.put("partVariation", round(pv, 5));
            results.put("totalVariation", round(tv, 5));
            results.put("percentEV", round(percentEV, 2));
            results.put("percentAV", round(percentAV, 2));
            results.put("percentGRR", round(percentGRR, 2));
            results.put("percentPV", round(percentPV, 2));
            results.put("numberOfDistinctCategories", ndcInt);
            results.put("status", status);
            results.put("tolerance", round(tolerance, 6));
            results.put("averageRange", round(averageRange, 5));
            results.put("overallAverage", round(overallAverage, 5));
            results.put("xDiff", round(xDiff, 5));
            results.put("rangeOfPartAverages", round(rangeOfPartAverages, 5));
            results.put("k1", k1);
            results.put("k2", k2);
            results.put("k3", k3);

            // Store detailed appraiser data
            Map<String, Object> appraiserData = new HashMap<>();
            for (int a = 0; a < numAppraisers; a++) {
                Map<String, Object> appraiserInfo = new HashMap<>();
                appraiserInfo.put("overallAverage", round(appraiserOverallAverages[a], 2));
                appraiserInfo.put("overallRange", round(appraiserOverallRanges[a], 2));
                appraiserInfo.put("partAverages", Arrays.stream(appraiserPartAverages[a])
                        .mapToObj(avg -> round(avg, 3)).toArray());
                appraiserInfo.put("partRanges", Arrays.stream(appraiserPartRanges[a])
                        .mapToObj(rng -> round(rng, 3)).toArray());
                appraiserData.put(String.valueOf(a + 1), appraiserInfo);
            }
            results.put("appraiserData", appraiserData);

            // Store part averages
            results.put("partAverages", Arrays.stream(partAverages)
                    .mapToObj(avg -> round(avg, 3)).toArray());

            log.info("GRR Calculation Complete: {}% GRR, Status: {}", percentGRR, status);
            return results;

        } catch (Exception e) {
            log.error("Error calculating GRR: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to calculate GRR: " + e.getMessage());
        }
    }

    private double[][][] convertTo3DArray(
            Map<String, Map<String, Map<String, Double>>> measurementData,
            int numAppraisers, int numParts, int numTrials) {

        double[][][] data = new double[numAppraisers][numParts][numTrials];

        for (int a = 0; a < numAppraisers; a++) {
            String appraiserKey = String.valueOf(a + 1);
            Map<String, Map<String, Double>> appraiserData = measurementData.get(appraiserKey);

            if (appraiserData == null) continue;

            for (int p = 0; p < numParts; p++) {
                String partKey = String.valueOf(p + 1);
                Map<String, Double> partData = appraiserData.get(partKey);

                if (partData == null) continue;

                for (int t = 0; t < numTrials; t++) {
                    String trialKey = String.valueOf(t + 1);
                    Double value = partData.get(trialKey);
                    if (value != null) {
                        data[a][p][t] = value;
                    }
                }
            }
        }

        return data;
    }

    // Calculate appraiser averages per part (for each appraiser, average of trials per part)
    private double[][] calculateAppraiserPartAverages(double[][][] data, int numAppraisers, int numParts, int numTrials) {
        double[][] averages = new double[numAppraisers][numParts];

        for (int a = 0; a < numAppraisers; a++) {
            for (int p = 0; p < numParts; p++) {
                double sum = 0;
                int count = 0;

                for (int t = 0; t < numTrials; t++) {
                    if (data[a][p][t] != 0) {
                        sum += data[a][p][t];
                        count++;
                    }
                }

                averages[a][p] = count > 0 ? sum / count : 0;
            }
        }

        return averages;
    }

    // Calculate overall average for each appraiser (average of all their part averages)
    private double[] calculateAppraiserOverallAverages(double[][] appraiserPartAverages, int numAppraisers, int numParts) {
        double[] overallAverages = new double[numAppraisers];

        for (int a = 0; a < numAppraisers; a++) {
            double sum = 0;
            int count = 0;
            for (int p = 0; p < numParts; p++) {
                if (appraiserPartAverages[a][p] != 0) {
                    sum += appraiserPartAverages[a][p];
                    count++;
                }
            }
            overallAverages[a] = count > 0 ? sum / count : 0;
        }

        return overallAverages;
    }

    // Calculate range per part for each appraiser (max - min of trials for each part)
    private double[][] calculateAppraiserPartRanges(double[][][] data, int numAppraisers, int numParts, int numTrials) {
        double[][] ranges = new double[numAppraisers][numParts];

        for (int a = 0; a < numAppraisers; a++) {
            for (int p = 0; p < numParts; p++) {
                double min = Double.MAX_VALUE;
                double max = Double.MIN_VALUE;

                for (int t = 0; t < numTrials; t++) {
                    if (data[a][p][t] != 0) {
                        min = Math.min(min, data[a][p][t]);
                        max = Math.max(max, data[a][p][t]);
                    }
                }

                ranges[a][p] = (min == Double.MAX_VALUE || max == Double.MIN_VALUE) ? 0 : max - min;
            }
        }

        return ranges;
    }

    // Calculate overall range for each appraiser (average of their part ranges)
    private double[] calculateAppraiserOverallRanges(double[][] appraiserPartRanges, int numAppraisers, int numParts) {
        double[] overallRanges = new double[numAppraisers];

        for (int a = 0; a < numAppraisers; a++) {
            double sum = 0;
            int count = 0;
            for (int p = 0; p < numParts; p++) {
                if (appraiserPartRanges[a][p] != 0) {
                    sum += appraiserPartRanges[a][p];
                    count++;
                }
            }
            overallRanges[a] = count > 0 ? sum / count : 0;
        }

        return overallRanges;
    }

    // Calculate range of part averages (Rp)
    private double calculateRangeOfPartAverages(double[] partAverages) {
        double min = Arrays.stream(partAverages).filter(avg -> avg != 0).min().orElse(0.0);
        double max = Arrays.stream(partAverages).filter(avg -> avg != 0).max().orElse(0.0);
        return max - min;
    }

    // Calculate XDIFF (difference between max and min appraiser overall averages)
    private double calculateXDiff(double[] appraiserOverallAverages) {
        double min = Arrays.stream(appraiserOverallAverages).filter(avg -> avg != 0).min().orElse(0.0);
        double max = Arrays.stream(appraiserOverallAverages).filter(avg -> avg != 0).max().orElse(0.0);
        return max - min;
    }

    private double[] calculatePartAverages(double[][][] data, int numAppraisers, int numParts, int numTrials) {
        double[] averages = new double[numParts];

        for (int p = 0; p < numParts; p++) {
            double sum = 0;
            int count = 0;

            for (int a = 0; a < numAppraisers; a++) {
                for (int t = 0; t < numTrials; t++) {
                    if (data[a][p][t] != 0) {
                        sum += data[a][p][t];
                        count++;
                    }
                }
            }

            averages[p] = count > 0 ? sum / count : 0;
        }

        return averages;
    }

    private double calculateOverallAverage(double[][][] data, int numAppraisers, int numParts, int numTrials) {
        double sum = 0;
        int count = 0;

        for (int a = 0; a < numAppraisers; a++) {
            for (int p = 0; p < numParts; p++) {
                for (int t = 0; t < numTrials; t++) {
                    if (data[a][p][t] != 0) {
                        sum += data[a][p][t];
                        count++;
                    }
                }
            }
        }

        return count > 0 ? sum / count : 0;
    }


    private String determineStatus(double percentGRR) {
        if (percentGRR <= 10) return "PASSED";
        if (percentGRR <= 30) return "MARGINAL";
        return "FAILED";
    }

    private double round(double value, int places) {
        if (places < 0) throw new IllegalArgumentException();
        long factor = (long) Math.pow(10, places);
        value = value * factor;
        long tmp = Math.round(value);
        return (double) tmp / factor;
    }
}