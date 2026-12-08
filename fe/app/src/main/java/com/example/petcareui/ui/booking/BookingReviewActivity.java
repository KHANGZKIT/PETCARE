package com.example.petcareui.ui.booking;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.petcareui.R;
import com.example.petcareui.data.api.ApiClient;
import com.example.petcareui.data.api.ApiErrorParser;
import com.example.petcareui.data.dto.request.AppointmentRequest;
import com.example.petcareui.data.dto.response.AppointmentResponse;
import com.example.petcareui.data.model.ClinicItem;
import com.example.petcareui.data.model.DateItem;
import com.example.petcareui.data.model.PetItem;
import com.example.petcareui.data.model.ServiceItem;
import com.example.petcareui.data.model.TimeSlotItem;
import com.example.petcareui.databinding.ActivityBookingReviewBinding;
import com.example.petcareui.ui.clinic.ClinicListActivity;
import com.example.petcareui.ui.pets.MyPetsActivity;
import com.example.petcareui.utils.UiMotionUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Màn hình C10: Xác nhận thông tin (Booking Review) - Bước 4/4 của luồng đặt lịch.
 * Bám sát nguyên mẫu React C10BookingReview và Design System Spec (hỗ trợ cả 3 trạng thái: Mặc định, Đang gửi, Khung giờ bị chiếm).
 */
public class BookingReviewActivity extends AppCompatActivity {

    public static final String EXTRA_CLINIC = "extra_clinic";
    public static final String EXTRA_SELECTED_SERVICE = "extra_selected_service";
    public static final String EXTRA_SELECTED_DATE = "extra_selected_date";
    public static final String EXTRA_SELECTED_TIME = "extra_selected_time";
    public static final String EXTRA_SELECTED_PET = "extra_selected_pet";
    public static final String EXTRA_STATE = "extra_state"; // "default", "loading", "conflict"

    private ActivityBookingReviewBinding binding;

    private ClinicItem clinicItem;
    private ServiceItem serviceItem;
    private DateItem dateItem;
    private TimeSlotItem timeSlotItem;
    private PetItem petItem;
    private String currentState = "default";

    private final ActivityResultLauncher<Intent> editServiceLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null
                        && result.getData().hasExtra(SelectServiceActivity.EXTRA_SELECTED_SERVICE)) {
                    try {
                        ServiceItem updated = (ServiceItem) result.getData()
                                .getSerializableExtra(SelectServiceActivity.EXTRA_SELECTED_SERVICE);
                        if (updated != null) {
                            serviceItem = updated;
                            populateData();
                        }
                    } catch (Exception ignored) {
                    }
                }
            });

    private final ActivityResultLauncher<Intent> editDateTimeLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                    try {
                        if (result.getData().hasExtra(DateTimeActivity.EXTRA_SELECTED_DATE)) {
                            DateItem updatedDate = (DateItem) result.getData()
                                    .getSerializableExtra(DateTimeActivity.EXTRA_SELECTED_DATE);
                            if (updatedDate != null) dateItem = updatedDate;
                        }
                        if (result.getData().hasExtra(DateTimeActivity.EXTRA_SELECTED_TIME)) {
                            TimeSlotItem updatedTime = (TimeSlotItem) result.getData()
                                    .getSerializableExtra(DateTimeActivity.EXTRA_SELECTED_TIME);
                            if (updatedTime != null) timeSlotItem = updatedTime;
                        }
                        populateData();
                        if ("conflict".equals(currentState)) {
                            applyState("default");
                        }
                    } catch (Exception ignored) {
                    }
                }
            });

    private final ActivityResultLauncher<Intent> editPetLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK && result.getData() != null
                        && result.getData().hasExtra(EXTRA_SELECTED_PET)) {
                    try {
                        PetItem updatedPet = (PetItem) result.getData()
                                .getSerializableExtra(EXTRA_SELECTED_PET);
                        if (updatedPet != null) {
                            petItem = updatedPet;
                            populateData();
                        }
                    } catch (Exception ignored) {
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookingReviewBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        UiMotionUtils.applyWindowInsets(binding.getRoot(), binding.layoutTopHeader, binding.layoutStickyBottom);
        UiMotionUtils.attachSpringTouch(binding.btnBack, binding.btnConfirmBooking, binding.btnPickOtherSlot);

        extractIntentData();
        setupTopBar();
        populateData();
        setupEditActions();
        setupSubmissionActions();
        applyState(currentState);
    }

    private void extractIntentData() {
        if (getIntent().hasExtra(EXTRA_CLINIC)) {
            try {
                clinicItem = (ClinicItem) getIntent().getSerializableExtra(EXTRA_CLINIC);
            } catch (Exception ignored) {
            }
        }
        if (getIntent().hasExtra(EXTRA_SELECTED_SERVICE)) {
            try {
                serviceItem = (ServiceItem) getIntent().getSerializableExtra(EXTRA_SELECTED_SERVICE);
            } catch (Exception ignored) {
            }
        }
        if (getIntent().hasExtra(EXTRA_SELECTED_DATE)) {
            try {
                dateItem = (DateItem) getIntent().getSerializableExtra(EXTRA_SELECTED_DATE);
            } catch (Exception ignored) {
            }
        }
        if (getIntent().hasExtra(EXTRA_SELECTED_TIME)) {
            try {
                timeSlotItem = (TimeSlotItem) getIntent().getSerializableExtra(EXTRA_SELECTED_TIME);
            } catch (Exception ignored) {
            }
        }
        if (getIntent().hasExtra(EXTRA_SELECTED_PET)) {
            try {
                petItem = (PetItem) getIntent().getSerializableExtra(EXTRA_SELECTED_PET);
            } catch (Exception ignored) {
            }
        }
        if (getIntent().hasExtra(EXTRA_STATE)) {
            currentState = getIntent().getStringExtra(EXTRA_STATE);
        }

        // Dữ liệu mẫu chuẩn nếu mở độc lập
        if (clinicItem == null) {
            clinicItem = new ClinicItem(
                    "1", "Bệnh viện Thú y Tropicpet Cầu Giấy", "Số 8 Trần Quốc Hoàn, Cầu Giấy, Hà Nội", 4.8, 214, "1,2 km", true, "Thứ 2 – CN · 08:00 – 20:00"
            );
        }
        if (serviceItem == null) {
            serviceItem = new ServiceItem("2", "Tiêm phòng", "Vaccine thiết yếu cho chó và mèo, khám sức khỏe trước khi tiêm.", "20 phút", "250.000 ₫", R.drawable.ic_syringe);
        }
        if (dateItem == null) {
            java.time.LocalDate today = java.time.LocalDate.now();
            String dayOfWeekStr = "T2";
            String fullDay = "Thứ 2";
            switch (today.getDayOfWeek()) {
                case MONDAY: dayOfWeekStr = "T2"; fullDay = "Thứ 2"; break;
                case TUESDAY: dayOfWeekStr = "T3"; fullDay = "Thứ 3"; break;
                case WEDNESDAY: dayOfWeekStr = "T4"; fullDay = "Thứ 4"; break;
                case THURSDAY: dayOfWeekStr = "T5"; fullDay = "Thứ 5"; break;
                case FRIDAY: dayOfWeekStr = "T6"; fullDay = "Thứ 6"; break;
                case SATURDAY: dayOfWeekStr = "T7"; fullDay = "Thứ 7"; break;
                case SUNDAY: dayOfWeekStr = "CN"; fullDay = "Chủ nhật"; break;
            }
            String formattedDate = fullDay + ", " + String.format(java.util.Locale.US, "%02d/%02d/%d", today.getDayOfMonth(), today.getMonthValue(), today.getYear());
            String shortDate = fullDay + " · " + String.format(java.util.Locale.US, "%02d/%02d", today.getDayOfMonth(), today.getMonthValue());
            dateItem = new DateItem(dayOfWeekStr, String.valueOf(today.getDayOfMonth()), formattedDate, shortDate, 6, "selected", today.toString());
        }
        if (timeSlotItem == null) {
            timeSlotItem = new TimeSlotItem(1L, "10:00", "selected");
        }
        if (petItem == null) {
            petItem = new PetItem("1", "Mochi", "Chó", "Pomeranian", "2 tuổi", "12/03/2024", "Cái", "3,4 kg", R.drawable.img_pet_mochi);
        }
    }

    private void setupTopBar() {
        binding.btnBack.setOnClickListener(v -> finish());
    }

    private void populateData() {
        // Hàng 1: Phòng khám
        binding.tvClinicName.setText(clinicItem.getName());
        binding.tvClinicArea.setText(clinicItem.getArea());

        // Hàng 2: Dịch vụ
        binding.tvServiceName.setText(serviceItem.getName());
        binding.tvServiceDurationPrice.setText(serviceItem.getDuration() + " · " + serviceItem.getPrice());
        binding.ivServiceIcon.setImageResource(serviceItem.getIconResId());

        // Hàng 3: Ngày & giờ khám
        binding.tvDateTime.setText(dateItem.getFullDate() + " · " + timeSlotItem.getTime());

        // Hàng 4: Thú cưng
        String petName = petItem.getName() != null ? petItem.getName().trim() : "Bé cưng";
        String petBreed = petItem.getBreed() != null ? petItem.getBreed().trim() : "";
        String petSpecies = petItem.getSpecies() != null ? petItem.getSpecies().trim() : "";
        String breedOrSpecies = !petBreed.isEmpty() ? petBreed : petSpecies;
        binding.tvPetNameBreed.setText(!breedOrSpecies.isEmpty() ? petName + " · " + breedOrSpecies : petName);

        String petAge = petItem.getAge() != null ? petItem.getAge().trim() : "";
        String petSex = petItem.getSex() != null ? petItem.getSex().replace("♂", "").replace("♀", "").trim() : "";
        if (!petAge.isEmpty() && !petSex.isEmpty()) {
            binding.tvPetAgeSex.setText(petAge + " · " + petSex);
            binding.tvPetAgeSex.setVisibility(View.VISIBLE);
        } else if (!petAge.isEmpty()) {
            binding.tvPetAgeSex.setText(petAge);
            binding.tvPetAgeSex.setVisibility(View.VISIBLE);
        } else if (!petSex.isEmpty()) {
            binding.tvPetAgeSex.setText(petSex);
            binding.tvPetAgeSex.setVisibility(View.VISIBLE);
        } else {
            binding.tvPetAgeSex.setVisibility(View.GONE);
        }

        // Tổng ước tính
        binding.tvEstimatedTotal.setText(serviceItem.getPrice());
    }

    private void setupEditActions() {
        // Sửa Phòng khám -> Mở danh sách chọn cơ sở khác, giữ sẵn thú cưng đã chọn
        binding.btnEditClinic.setOnClickListener(v -> {
            Intent intent = new Intent(this, ClinicListActivity.class);
            intent.putExtra(ClinicListActivity.EXTRA_TAB_MODE, false);
            if (petItem != null) {
                intent.putExtra(ClinicListActivity.EXTRA_PRESELECTED_PET, petItem);
            }
            startActivity(intent);
        });

        // Sửa Dịch vụ -> Sửa tại chỗ, quay thẳng về Bước 4/4 (giữ ngày giờ, thú cưng & ghi chú)
        binding.btnEditService.setOnClickListener(v -> {
            Intent intent = new Intent(this, SelectServiceActivity.class);
            intent.putExtra(SelectServiceActivity.EXTRA_CLINIC, clinicItem);
            intent.putExtra(SelectServiceActivity.EXTRA_SELECTED_SERVICE, serviceItem);
            intent.putExtra(SelectServiceActivity.EXTRA_EDIT_FROM_REVIEW, true);
            editServiceLauncher.launch(intent);
        });

        // Sửa Ngày & giờ -> Sửa tại chỗ, quay thẳng về Bước 4/4 (giữ dịch vụ, thú cưng & ghi chú)
        binding.btnEditDateTime.setOnClickListener(v -> launchEditDateTime());

        // Sửa Thú cưng -> Sửa tại chỗ, quay thẳng về Bước 4/4 (giữ dịch vụ, ngày giờ & ghi chú)
        binding.btnEditPet.setOnClickListener(v -> {
            Intent intent = new Intent(this, MyPetsActivity.class);
            intent.putExtra(MyPetsActivity.EXTRA_BOOKING_MODE, true);
            intent.putExtra(MyPetsActivity.EXTRA_PRESELECTED_PET, petItem);
            intent.putExtra(MyPetsActivity.EXTRA_EDIT_FROM_REVIEW, true);
            editPetLauncher.launch(intent);
        });
    }

    private void launchEditDateTime() {
        Intent intent = new Intent(this, DateTimeActivity.class);
        intent.putExtra(DateTimeActivity.EXTRA_CLINIC, clinicItem);
        intent.putExtra(DateTimeActivity.EXTRA_SELECTED_SERVICE, serviceItem);
        intent.putExtra(DateTimeActivity.EXTRA_SELECTED_DATE, dateItem);
        intent.putExtra(DateTimeActivity.EXTRA_SELECTED_TIME, timeSlotItem);
        intent.putExtra(DateTimeActivity.EXTRA_EDIT_FROM_REVIEW, true);
        editDateTimeLauncher.launch(intent);
    }

    private void setupSubmissionActions() {
        // Nút Xác nhận đặt lịch (Mặc định)
        binding.btnConfirmBooking.setOnClickListener(v -> {
            applyState("loading");

            Long clinicId = clinicItem != null ? clinicItem.getNumericId() : null;
            Long serviceId = serviceItem != null ? serviceItem.getNumericId() : null;
            Long slotId = timeSlotItem != null ? timeSlotItem.getId() : null;
            Long petId = petItem != null ? petItem.getNumericId() : null;

            if (clinicId == null || serviceId == null || slotId == null || petId == null) {
                applyState("default");
                Toast.makeText(this, "Thông tin đặt lịch chưa đầy đủ. Vui lòng kiểm tra lại dịch vụ, khung giờ và thú cưng.", Toast.LENGTH_LONG).show();
                return;
            }

            String rawNote = binding.etBookingNote.getText() != null
                    ? binding.etBookingNote.getText().toString().trim() : "";
            String noteToSend = rawNote.isEmpty() ? null : rawNote;

            AppointmentRequest request = new AppointmentRequest(petId, clinicId, serviceId, slotId, noteToSend);
            ApiClient.getAppointmentApi().createAppointment(request).enqueue(new Callback<AppointmentResponse>() {
                @Override
                public void onResponse(Call<AppointmentResponse> call, Response<AppointmentResponse> response) {
                    if (isFinishing() || isDestroyed()) return;
                    if (response.isSuccessful() && response.body() != null) {
                        AppointmentResponse created = response.body();
                        com.example.petcareui.data.model.AppointmentItem apptItem = created.toAppointmentItem();
                        if ((apptItem.getNote() == null || apptItem.getNote().isEmpty()) && noteToSend != null) {
                            apptItem.setNote(noteToSend);
                        }
                        if (clinicItem != null) {
                            if (apptItem.getClinicPhone() == null || apptItem.getClinicPhone().isEmpty()) {
                                apptItem.setClinicPhone(clinicItem.getPhone());
                            }
                            if (apptItem.getClinicAddress() == null || apptItem.getClinicAddress().isEmpty()) {
                                apptItem.setClinicAddress(clinicItem.getAddress());
                            }
                            if (apptItem.getClinicLatitude() == null) {
                                apptItem.setClinicLatitude(clinicItem.getLatitude());
                            }
                            if (apptItem.getClinicLongitude() == null) {
                                apptItem.setClinicLongitude(clinicItem.getLongitude());
                            }
                        }
                        if (petItem != null) {
                            if (apptItem.getPetBreed() == null || apptItem.getPetBreed().isEmpty()) {
                                apptItem.setPetBreed(petItem.getBreed());
                            }
                            if (apptItem.getPetAge() == null || apptItem.getPetAge().isEmpty()) {
                                apptItem.setPetAge(petItem.getAge());
                            }
                            if (apptItem.getPetGender() == null || apptItem.getPetGender().isEmpty()) {
                                apptItem.setPetGender(petItem.getSex());
                            }
                        }
                        String ref = apptItem.getRef();
                        Intent intent = new Intent(BookingReviewActivity.this, BookingSuccessActivity.class);
                        intent.putExtra(BookingSuccessActivity.EXTRA_CLINIC, clinicItem);
                        intent.putExtra(BookingSuccessActivity.EXTRA_SELECTED_SERVICE, serviceItem);
                        intent.putExtra(BookingSuccessActivity.EXTRA_SELECTED_DATE, dateItem);
                        intent.putExtra(BookingSuccessActivity.EXTRA_SELECTED_TIME, timeSlotItem);
                        intent.putExtra(BookingSuccessActivity.EXTRA_SELECTED_PET, petItem);
                        intent.putExtra(BookingSuccessActivity.EXTRA_BOOKING_REF, ref);
                        intent.putExtra(BookingSuccessActivity.EXTRA_CREATED_APPT, apptItem);
                        startActivity(intent);
                        finish();
                    } else if (response.code() == 409) {
                        applyState("conflict");
                    } else {
                        applyState("default");
                        String errMsg = ApiErrorParser.getMessage(response, "Không thể đặt lịch. Vui lòng thử lại sau.");
                        Toast.makeText(BookingReviewActivity.this, errMsg, Toast.LENGTH_LONG).show();
                    }
                }

                @Override
                public void onFailure(Call<AppointmentResponse> call, Throwable t) {
                    if (isFinishing() || isDestroyed()) return;
                    applyState("default");
                    Toast.makeText(BookingReviewActivity.this, "Lỗi kết nối máy chủ khi đặt lịch.", Toast.LENGTH_SHORT).show();
                }
            });
        });

        // Nút "Chọn giờ khác" khi bị xung đột (Conflict State) -> chọn lại ngay, quay thẳng về Bước 4/4
        binding.btnPickOtherSlot.setOnClickListener(v -> launchEditDateTime());

        // Nút "Xem lại sau" khi bị xung đột
        binding.btnReviewLater.setOnClickListener(v -> finish());
    }

    /**
     * Chuyển đổi linh hoạt giữa 3 trạng thái theo Spec: "default", "loading", "conflict"
     */
    public void applyState(String state) {
        currentState = state;

        if ("conflict".equals(state)) {
            // Trạng thái 3: Khung giờ bị chiếm
            binding.layoutNoticeWarning.setVisibility(View.GONE);
            binding.layoutNoticeConflict.setVisibility(View.VISIBLE);
            binding.layoutSubmittingToast.setVisibility(View.GONE);
            binding.layoutConflictStatusBar.setVisibility(View.VISIBLE);
            binding.layoutDefaultButtons.setVisibility(View.GONE);
            binding.layoutConflictButtons.setVisibility(View.VISIBLE);
        } else if ("loading".equals(state)) {
            // Trạng thái 2: Đang gửi yêu cầu
            binding.layoutNoticeWarning.setVisibility(View.VISIBLE);
            binding.layoutNoticeConflict.setVisibility(View.GONE);
            binding.layoutSubmittingToast.setVisibility(View.VISIBLE);
            binding.layoutConflictStatusBar.setVisibility(View.GONE);
            binding.layoutDefaultButtons.setVisibility(View.VISIBLE);
            binding.layoutConflictButtons.setVisibility(View.GONE);

            binding.btnConfirmBooking.setText("Đang gửi yêu cầu…");
            binding.btnConfirmBooking.setEnabled(false);
        } else {
            // Trạng thái 1: Mặc định
            binding.layoutNoticeWarning.setVisibility(View.VISIBLE);
            binding.layoutNoticeConflict.setVisibility(View.GONE);
            binding.layoutSubmittingToast.setVisibility(View.GONE);
            binding.layoutConflictStatusBar.setVisibility(View.GONE);
            binding.layoutDefaultButtons.setVisibility(View.VISIBLE);
            binding.layoutConflictButtons.setVisibility(View.GONE);

            binding.btnConfirmBooking.setText("Xác nhận đặt lịch");
            binding.btnConfirmBooking.setEnabled(true);
        }
    }
}
