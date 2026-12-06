package com.akmalshb.callblocker;

import android.Manifest;
import android.app.role.RoleManager;
import android.content.Intent;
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

    private static final int REQUEST_ROLE_CALL_SCREENING = 101;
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

        checkRuntimePermissions();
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
                checkRuntimePermissions();
                requestCallScreeningRole();
            }
        });
    }

    private void checkRuntimePermissions() {
        String[] perms = new String[]{
                Manifest.permission.READ_PHONE_STATE,
                Manifest.permission.READ_CALL_LOG
        };
        boolean needRequest = false;
        for (String p : perms) {
            if (ContextCompat.checkSelfPermission(this, p) != PackageManager.PERMISSION_GRANTED) {
                needRequest = true;
                break;
            }
        }
        if (needRequest) {
            ActivityCompat.requestPermissions(this, perms, REQUEST_PERMISSIONS);
        }
    }

    private void loadNumbers() {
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

    private void requestCallScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            RoleManager roleManager = (RoleManager) getSystemService(ROLE_SERVICE);
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                if (!roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                    Intent intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING);
                    startActivityForResult(intent, REQUEST_ROLE_CALL_SCREENING);
                } else {
                    Toast.makeText(this, "Qo'ng'iroq bloklash allaqachon yoqilgan", Toast.LENGTH_SHORT).show();
                }
                return;
            }
        }
        startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
    }
}
