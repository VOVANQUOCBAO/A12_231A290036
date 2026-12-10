package vn.edu.vhu.ltdd.a12sqlite;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/**
 * Lab A12 — Quản lý sinh viên bằng SQLite.
 * Activity KHÔNG chứa câu lệnh SQL nào: mọi truy cập CSDL đi qua SinhVienDao.
 *
 * Bài nâng cao đã làm:
 *  - NC1: lưu tên lớp mặc định bằng SharedPreferences.
 *  - NC2: thống kê số sinh viên đạt (điểm ≥ 5) và điểm cao nhất.
 */
public class MainActivity extends AppCompatActivity {

    private static final String TAG = "A12_231A290036";

    // NC1 — SharedPreferences chỉ giữ MỘT giá trị nhỏ (lớp mặc định), không phải dữ liệu bảng
    private static final String PREFS = "cai_dat";
    private static final String KEY_LOP_MAC_DINH = "lop_mac_dinh";

    private SinhVienDao dao;
    private final List<SinhVien> danhSach = new ArrayList<>();
    private SinhVienAdapter adapter;
    private SharedPreferences prefs;

    private EditText edtMaSv, edtHoTen, edtLop, edtDiem;
    private TextView tvThongKe, tvThongKeNc2;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        final int pad = (int) (12 * getResources().getDisplayMetrics().density + 0.5f);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.ime());
            v.setPadding(pad + bars.left, pad + bars.top, pad + bars.right, pad + bars.bottom);
            return insets;
        });

        edtMaSv = findViewById(R.id.edtMaSv);
        edtHoTen = findViewById(R.id.edtHoTen);
        edtLop = findViewById(R.id.edtLop);
        edtDiem = findViewById(R.id.edtDiem);
        tvThongKe = findViewById(R.id.tvThongKe);
        tvThongKeNc2 = findViewById(R.id.tvThongKeNc2);
        Button btnThem = findViewById(R.id.btnThem);

        RecyclerView rv = findViewById(R.id.rvSinhVien);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SinhVienAdapter(danhSach);
        rv.setAdapter(adapter);

        // NC1: đọc lớp mặc định đã lưu lần trước
        prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        edtLop.setText(prefs.getString(KEY_LOP_MAC_DINH, ""));

        // Tạo DAO — chính lúc này tệp .db được tạo nếu chưa có
        dao = new SinhVienDao(this);
        napDanhSach();

        btnThem.setOnClickListener(v -> themSinhVien());
    }

    /** Đọc lại toàn bộ dữ liệu từ CSDL và vẽ lại danh sách. */
    private void napDanhSach() {
        danhSach.clear();
        danhSach.addAll(dao.layTatCa());
        adapter.notifyDataSetChanged();
        tvThongKe.setText(getString(R.string.thong_ke, dao.dem(), dao.diemTrungBinh()));
        tvThongKeNc2.setText(getString(R.string.thong_ke_nc2, dao.demDat(), dao.diemCaoNhat()));
        Log.d(TAG, "Nạp " + danhSach.size() + " sinh viên từ CSDL");
    }

    private void themSinhVien() {
        String maSv = edtMaSv.getText().toString().trim();
        String hoTen = edtHoTen.getText().toString().trim();
        String lop = edtLop.getText().toString().trim();
        String diemStr = edtDiem.getText().toString().trim();

        if (maSv.length() != 10) {
            edtMaSv.setError(getString(R.string.err_ma_sv));
            edtMaSv.requestFocus();
            return;
        }
        if (hoTen.isEmpty()) {
            edtHoTen.setError(getString(R.string.err_ho_ten));
            edtHoTen.requestFocus();
            return;
        }
        double diem;
        try {
            diem = Double.parseDouble(diemStr);
        } catch (NumberFormatException e) {
            edtDiem.setError(getString(R.string.err_diem));
            edtDiem.requestFocus();
            return;
        }
        if (diem < 0 || diem > 10) {
            edtDiem.setError(getString(R.string.err_diem_range));
            edtDiem.requestFocus();
            return;
        }

        long id = dao.themMoi(new SinhVien(maSv, hoTen, lop, diem));
        if (id == -1) {
            // Vi phạm ràng buộc UNIQUE của cột ma_sv
            edtMaSv.setError(getString(R.string.err_trung_ma));
            edtMaSv.requestFocus();
            Toast.makeText(this, R.string.err_trung_ma, Toast.LENGTH_SHORT).show();
            return;
        }

        Log.d(TAG, "Đã thêm sinh viên, id = " + id);
        Toast.makeText(this, getString(R.string.da_them, id), Toast.LENGTH_SHORT).show();

        // NC1: ghi lớp vừa dùng làm mặc định cho lần sau (apply = ghi nền, không chặn UI)
        prefs.edit().putString(KEY_LOP_MAC_DINH, lop).apply();

        edtMaSv.setText("");
        edtHoTen.setText("");
        edtDiem.setText("");
        edtMaSv.requestFocus();

        napDanhSach(); // đọc lại từ CSDL để chắc chắn màn hình khớp dữ liệu thật
    }

    @Override
    protected void onDestroy() {
        dao.dong(); // trả lại kết nối CSDL
        super.onDestroy();
    }
}
