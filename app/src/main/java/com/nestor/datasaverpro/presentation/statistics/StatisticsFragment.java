package com.nestor.datasaverpro.presentation.statistics;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.core.content.ContextCompat;

import com.nestor.datasaverpro.R;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.nestor.datasaverpro.core.utils.DataFormatter;
import com.nestor.datasaverpro.data.entities.DailySummaryEntity;
import com.nestor.datasaverpro.databinding.FragmentStatisticsBinding;
import com.nestor.datasaverpro.presentation.common.BaseFragment;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.text.ParseException;
import java.text.SimpleDateFormat;

public class StatisticsFragment extends BaseFragment<FragmentStatisticsBinding> {

    private StatisticsViewModel viewModel;
    private List<DailySummaryEntity> summaries = Collections.emptyList();
    private int selectedPeriod = R.id.button_period_daily;

    @NonNull
    @Override
    protected FragmentStatisticsBinding inflateBinding(@NonNull LayoutInflater inflater, @Nullable ViewGroup container) {
        return FragmentStatisticsBinding.inflate(inflater, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(StatisticsViewModel.class);

        setupChart();
        setupPeriodSelector();
        setupObservers();
    }

    private void setupPeriodSelector() {
        getBinding().groupStatisticsPeriod.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) return;
            selectedPeriod = checkedId;
            renderSelectedPeriod();
        });
    }

    private void setupChart() {
        getBinding().lineChart.setDrawGridBackground(false);
        getBinding().lineChart.getDescription().setEnabled(false);
        getBinding().lineChart.setTouchEnabled(true);
        getBinding().lineChart.setDragEnabled(true);
        getBinding().lineChart.setScaleEnabled(false);
        getBinding().lineChart.setPinchZoom(false);

        XAxis xAxis = getBinding().lineChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary_light));
        xAxis.setGranularity(1f);

        YAxis leftAxis = getBinding().lineChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setGridColor(ContextCompat.getColor(requireContext(), R.color.card_border_light));
        leftAxis.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_secondary_light));

        YAxis rightAxis = getBinding().lineChart.getAxisRight();
        rightAxis.setEnabled(false);
    }

    private void setupObservers() {
        viewModel.getRecentSummaries().observe(getViewLifecycleOwner(), summaries -> {
            this.summaries = summaries == null ? Collections.emptyList() : summaries;
            renderSelectedPeriod();
        });
    }

    private void renderSelectedPeriod() {
        if (summaries.isEmpty()) {
            showEmptyState();
            return;
        }

        List<DailySummaryEntity> chronological = new ArrayList<>(summaries);
        Collections.reverse(chronological);
        if (selectedPeriod == R.id.button_period_daily && chronological.size() > 7) {
            chronological = new ArrayList<>(chronological.subList(chronological.size() - 7, chronological.size()));
        }

        List<ChartBucket> buckets = aggregate(chronological, selectedPeriod);
        if (buckets.isEmpty()) {
            showEmptyState();
            return;
        }

        List<Entry> entries = new ArrayList<>();
        long total = 0L;
        long peak = 0L;
        List<String> dates = new ArrayList<>();
        int measuredDays = 0;
        for (ChartBucket bucket : buckets) {
            entries.add(new Entry(entries.size(), bucket.bytes / (1024f * 1024f)));
            dates.add(bucket.label);
            total += bucket.bytes;
            peak = Math.max(peak, bucket.bytes);
            measuredDays += bucket.dayCount;
        }
        getBinding().cardChart.setVisibility(View.VISIBLE);
        getBinding().tvStatisticsEmpty.setVisibility(View.GONE);
        getBinding().tvDailyAvg.setText(DataFormatter.formatBytes(total / Math.max(1, measuredDays)));
        getBinding().tvPeakUsage.setText(DataFormatter.formatBytes(peak));
        getBinding().lineChart.getXAxis().setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                int index = Math.round(value);
                if (index < 0 || index >= dates.size()) return "";
                return dates.get(index);
            }
        });
        applyDataSet(entries, getString(com.nestor.datasaverpro.R.string.mobile_data_usage_chart));
    }

    private List<ChartBucket> aggregate(List<DailySummaryEntity> daily, int period) {
        Map<String, ChartBucket> grouped = new LinkedHashMap<>();
        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat dailyLabel = new SimpleDateFormat("MM-dd", Locale.getDefault());
        SimpleDateFormat weeklyLabel = new SimpleDateFormat("MM-dd", Locale.getDefault());
        SimpleDateFormat monthlyLabel = new SimpleDateFormat("MMM", Locale.getDefault());

        for (DailySummaryEntity summary : daily) {
            long bytes = summary.getTotalMobileBytes();
            if (bytes < 0) continue;
            Date date;
            try {
                date = parser.parse(summary.getDateString());
            } catch (ParseException | NullPointerException ignored) {
                continue;
            }
            if (date == null) continue;

            Calendar calendar = Calendar.getInstance();
            calendar.setTime(date);
            String key;
            String label;
            if (period == R.id.button_period_weekly) {
                calendar.setFirstDayOfWeek(Calendar.MONDAY);
                calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                key = parser.format(calendar.getTime());
                label = weeklyLabel.format(calendar.getTime());
            } else if (period == R.id.button_period_monthly) {
                SimpleDateFormat monthKey = new SimpleDateFormat("yyyy-MM", Locale.US);
                key = monthKey.format(date);
                label = monthlyLabel.format(date);
            } else {
                key = summary.getDateString();
                label = dailyLabel.format(date);
            }

            ChartBucket bucket = grouped.get(key);
            if (bucket == null) {
                bucket = new ChartBucket(label);
                grouped.put(key, bucket);
            }
            bucket.bytes += bytes;
            bucket.dayCount++;
        }
        return new ArrayList<>(grouped.values());
    }

    private static final class ChartBucket {
        final String label;
        long bytes;
        int dayCount;

        ChartBucket(String label) {
            this.label = label;
        }
    }

    private void showEmptyState() {
        getBinding().lineChart.clear();
        getBinding().cardChart.setVisibility(View.GONE);
        getBinding().tvStatisticsEmpty.setVisibility(View.VISIBLE);
        getBinding().tvDailyAvg.setText(getString(com.nestor.datasaverpro.R.string.usage_unavailable));
        getBinding().tvPeakUsage.setText(getString(com.nestor.datasaverpro.R.string.usage_unavailable));
    }

    private void applyDataSet(List<Entry> entries, String label) {
        LineDataSet dataSet = new LineDataSet(entries, label);
        dataSet.setMode(LineDataSet.Mode.CUBIC_BEZIER);
        dataSet.setCubicIntensity(0.2f);
        dataSet.setColor(ContextCompat.getColor(requireContext(), R.color.primary));
        dataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.primary));
        dataSet.setCircleRadius(4f);
        dataSet.setLineWidth(2.5f);
        dataSet.setValueTextSize(9f);
        dataSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary_light));
        dataSet.setDrawFilled(true);
        dataSet.setFillColor(ContextCompat.getColor(requireContext(), R.color.primary_light));
        dataSet.setFillAlpha(40);

        LineData lineData = new LineData(dataSet);
        getBinding().lineChart.setData(lineData);
        getBinding().lineChart.animateY(800);
        getBinding().lineChart.invalidate();
    }
}
