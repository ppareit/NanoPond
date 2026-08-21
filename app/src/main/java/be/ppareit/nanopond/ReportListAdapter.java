/*******************************************************************************
 * Copyright (c) 2011 - 2018 Pieter Pareit.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 *
 * Contributors:
 *     Pieter Pareit - initial API and implementation
 ******************************************************************************/

package be.ppareit.nanopond;


import android.app.Activity;
import android.content.Context;
import android.util.Pair;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;

import be.ppareit.nanopond.core.NanoPond;


public class ReportListAdapter extends BaseAdapter {

    static final int ROW_COUNT = 8;

    private Activity activity;
    private NanoPond nanopond;
    private volatile NanoPond.Report report;

    private final Thread pollThread;
    private volatile boolean polling = true;

    public ReportListAdapter(Context context, NanoPond np) {
        activity = (Activity) context;
        nanopond = np;
        report = nanopond.getReport();

        pollThread = new Thread(() -> {
            try {
                Thread.sleep(1000);
                while (polling) {
                    report = nanopond.getReport();
                    activity.runOnUiThread(() -> notifyDataSetChanged());
                    Thread.sleep(100);
                }
            } catch (InterruptedException e) {
                // interrupted by stop(), nothing left to do
            }
        });
        pollThread.start();
    }

    /** Stops polling, called when the hosting view goes away. */
    public void stop() {
        polling = false;
        pollThread.interrupt();
    }

    @Override
    public int getCount() {
        return ROW_COUNT;
    }

    @Override
    public Pair<String, Long> getItem(int position) {
        switch (position) {
            case 0:
                return new Pair<>(getLabel(position), report.year);
            case 1:
                return new Pair<>(getLabel(position), report.energy);
            case 2:
                return new Pair<>(getLabel(position), report.maxGeneration);
            case 3:
                return new Pair<>(getLabel(position), report.activeCells);
            case 4:
                return new Pair<>(getLabel(position), report.viableReplicators);
            case 5:
                return new Pair<>(getLabel(position), report.kills);
            case 6:
                return new Pair<>(getLabel(position), report.replaced);
            case 7:
                return new Pair<>(getLabel(position), report.shares);
        }
        return null;
    }

    static String getLabel(int position) {
        switch (position) {
            case 0:
                return "Year";
            case 1:
                return "Energy";
            case 2:
                return "Max generation";
            case 3:
                return "Active cells";
            case 4:
                return "Viable replicators";
            case 5:
                return "Kills";
            case 6:
                return "Replaced";
            case 7:
                return "Shares";
            default:
                return null;
        }
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View v = convertView;
        if (v == null) {
            LayoutInflater li = activity.getLayoutInflater();
            v = li.inflate(R.layout.report_entry, null);
        }
        TextView keyView = v.findViewById(R.id.entry_key);
        TextView valueView = v.findViewById(R.id.entry_value);
        Pair<String, Long> item = getItem(position);
        keyView.setText(item.first);
        valueView.setText(item.second.toString());
        return v;
    }

}
