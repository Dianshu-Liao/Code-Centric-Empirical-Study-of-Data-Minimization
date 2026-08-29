package com.example.fileimportlogger;

import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;

import java.util.ArrayList;
import java.util.List;

public final class UriUtils {
    private UriUtils() {}

    public static List<Uri> extractUris(Intent data) {
        List<Uri> out = new ArrayList<>();

        Uri single = data.getData();
        if (single != null) out.add(single);

        ClipData clip = data.getClipData();
        if (clip != null) {
            for (int i = 0; i < clip.getItemCount(); i++) {
                ClipData.Item item = clip.getItemAt(i);
                Uri u = item.getUri();
                if (u != null) out.add(u);
            }
        }

        return out;
    }
}
