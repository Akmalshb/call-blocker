package com.akmalshb.callblocker;

import android.Manifest;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private static final int REQUEST_PERMISSIONS = 102;

    private EditText edittextNum;
    private Button buttonAdd;
    private Button buttonRole;
    private ListView listView;
    private ArrayList<String> numList;
    private ArrayAdapter<String> adapter;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        edittextNum = findViewById(R.id.edittext_num);
        buttonAdd = findViewById(R.id.button_add);
        buttonRole = findViewById(R.id.button_role);
        listView = findViewById(R.id.listview1);

        prefs = getSharedPreferences("blacklist_prefs", MODE_PRIVATE);
        numList = new ArrayList<>();
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, numList);
        listView.setAdapter(adapter);

        checkAndRequestPermissions();
        loadNumbers();

        buttonAdd.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String cleanNum = edittextNum.getText().toString().replaceAll("[^0-9]", "");
                if (cleanNum.isEmpty()) {
                    Toast.makeText(MainActivity.this, "Raqam kiriting", Toast.LENGTH_SHORT).show();
                    return;
                }
                if (!numList.contains(cleanNum)) {
                    numList.add(cleanNum);
                    saveNumbers();
                    adapter.notifyDataSetChanged();
                    edittextNum.setText("");
                    Toast.makeText(MainActivity.this, "Qo'shildi: " + cleanNum, Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(MainActivity.this, "Bu raqam allaqachon bor", Toast.LENGTH_SHORT).show();
                }
            }
        });

        listView.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override
            public boolean onItemLongClick(AdapterView<?> parent, View view, int position, long id) {
                numList.remove(position);
                saveNumbers();
                adapter.notifyDataSetChanged();
                Toast.makeText(MainActivity.this, "Raqam o'chirildi", Toast.LENGTH_SHORT).show();
                return true;
            }
        });

        buttonRole.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkAndRequestPermissions();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    try {
                        android.content.Intent intent = new android.content.Intent(
                                android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS);
                        startActivity(intent);
                    } catch (Exception e) {
                        Toast.makeText(MainActivity.this, "Ruxsatlar tekshirildi", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(MainActivity.this, "Ruxsatlar tekshirildi", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void checkAndRequestPermissions() {
        java.util.List<String> needed = new java.util.ArrayList<>();
        needed.add(Manifest.permission.READ_PHONE_STATE);
        needed.add(Manifest.permission.READ_CALL_LOG);
        needed.add(Manifest.permission.WRITE_CALL_LOG);
        needed.add(Manifest.permission.PROCESS_OUTGOING_CALLS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            needed.add(Manifest.permission.ANSWER_PHONE_CALLS);
        }

        java.util.List<String> toAsk = new java.util.ArrayList<>();
        for (String p : needed) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                toAsk.add(p);
            }
        }
        if (!toAsk.isEmpty()) {
            ActivityCompat.requestPermissions(this, toAsk.toArray(new String[0]), REQUEST_PERMISSIONS);
        }
    }

    private void loadNumbers() {
        String lastLog = prefs.getString("last_log", "Hali qo'ng'iroq bo'lmadi");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setSubtitle(lastLog);
        }
        numList.clear();
        String saved = prefs.getString("numbers", "");
        if (!saved.isEmpty()) {
            for (String item : saved.split(",")) {
                String trimmed = item.trim();
                if (!trimmed.isEmpty()) {
                    numList.add(trimmed);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void saveNumbers() {
        prefs.edit().putString("numbers", TextUtils.join(",", numList)).apply();
    }
}
