package com.example.petcareui.ui.staff;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.example.petcareui.R;
import com.example.petcareui.data.api.ApiClient;
import com.example.petcareui.data.api.ApiErrorParser;
import com.example.petcareui.data.dto.response.AppointmentResponse;
import com.example.petcareui.data.model.StaffAppointmentItem;
import com.example.petcareui.databinding.ActivityStaffAppointmentDetailsBinding;
import com.example.petcareui.utils.UiMotionUtils;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class StaffAppointmentDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_REF = "extra_ref";
    public static final String EXTRA_APPT = "extra_appt";
    public static final String EXTRA_STATE = "extra_state";

    private ActivityStaffAppointmentDetailsBinding binding;
    private StaffAppointmentItem currentAppt;

    private String currentState = "default";
    private String selectedRejectReason = "Hết chỗ";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityStaffAppointmentDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        extractIntentData();
        if (isFinishing()) {
            return;
        }
        UiMotionUtils.applyWindowInsets(binding.getRoot(), binding.layoutAppBar, binding.layoutStickyBar);
        bindAppointmentData();
        setupAppBar();
        setupStateToggles();
        setupDialogInteractions();
        setupStickyBarActions();

        applyState(currentState);
        fetchLiveStaffAppointmentDetail();
        UiMotionUtils.animateEntranceSections(
                binding.layoutAppBar,
                binding.cardCustomerInfo,
                binding.cardPetInfo,
                binding.cardServiceInfo,
                binding.blockOwnerNote,
                binding.cardTimelineInfo
        );
    }

    private void extractIntentData() {
        if (getIntent().hasExtra(EXTRA_APPT)) {
            try {
                currentAppt = (StaffAppointmentItem) getIntent().getSerializableExtra(EXTRA_APPT);
            } catch (Exception ignored) {
            }
        }

        if (currentAppt == null) {
            Toast.makeText(this, "Không tìm thấy thông tin lịch hẹn", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (getIntent().hasExtra(EXTRA_STATE)) {
            currentState = getIntent().getStringExtra(EXTRA_STATE);
        } else {
            currentState = resolveStateFromStatus(currentAppt.getStatus());
        }
    }

    private String resolveStateFromStatus(String status) {
        if ("CONFIRMED".equalsIgnoreCase(status)) {
            return "success";
        } else if ("REJECTED".equalsIgnoreCase(status)) {
            return "rejected";
        } else if ("COMPLETED".equalsIgnoreCase(status)) {
            return "completed";
        } else if ("NO_SHOW".equalsIgnoreCase(status)) {
            return "no_show";
        } else if ("CANCELLED".equalsIgnoreCase(status)) {
            return "cancelled";
        }
        return "default";
    }

    private void fetchLiveStaffAppointmentDetail() {
        Long apptId = currentAppt != null ? currentAppt.getId() : null;
        if (apptId == null || apptId <= 0) return;

        ApiClient.getAppointmentApi().getStaffAppointmentDetail(apptId).enqueue(new Callback<AppointmentResponse>() {
            @Override
            public void onResponse(Call<AppointmentResponse> call, Response<AppointmentResponse> response) {
                if (isFinishing() || isDestroyed()) return;
                if (response.isSuccessful() && response.body() != null) {
                    currentAppt = response.body().toStaffAppointmentItem();
                    bindAppointmentData();
                    if (!"confirm-dialog".equals(currentState) && !"reject-dialog".equals(currentState)
                            && !getIntent().hasExtra(EXTRA_STATE)) {
                        applyState(resolveStateFromStatus(currentAppt.getStatus()));
                    }
                }
            }

            @Override
            public void onFailure(Call<AppointmentResponse> call, Throwable t) {
                // Giữ dữ liệu đã truyền qua Intent nếu mạng chập chờn
            }
        });
    }

    private void bindAppointmentData() {
        if (currentAppt == null) return;

        String naturalDate = StaffClinicHelper.formatNaturalDate(currentAppt.getDate());
        binding.tvApptDate.setText(naturalDate);

        updateStatusBadge(currentAppt.getStatus());
        binding.tvRequestedTime.setText(currentAppt.getRequested());

        binding.tvCustomerName.setText(currentAppt.getCustomer());
        binding.tvCustomerPhone.setText(currentAppt.getCustomerPhone());
        binding.tvCustomerSince.setText(currentAppt.getCustomerSince());

        String[] parts = currentAppt.getCustomer().split(" ");
        if (parts.length >= 2) {
            binding.tvCustomerInitials.setText(parts[0].substring(0, 1) + parts[parts.length - 1].substring(0, 1));
        } else if (parts.length == 1 && !parts[0].isEmpty()) {
            binding.tvCustomerInitials.setText(parts[0].substring(0, 1));
        }

        binding.btnCallCustomer.setOnClickListener(v -> {
            Intent callIntent = new Intent(Intent.ACTION_DIAL);
            callIntent.setData(Uri.parse("tel:" + currentAppt.getCustomerPhone().replaceAll("\\s+", "")));
            startActivity(callIntent);
        });

        binding.ivPetPhoto.setImageResource(currentAppt.getPetImgRes());
        binding.tvPetName.setText(currentAppt.getPet());
        binding.tvPetBreed.setText(currentAppt.getBreed());

        binding.tvServiceName.setText(currentAppt.getService());
        binding.tvDuration.setText("(" + currentAppt.getDuration() + ")");
        binding.tvDate.setText(naturalDate);
        binding.tvTime.setText(currentAppt.getTime());
        binding.tvPrice.setText(currentAppt.getPrice());

        if (currentAppt.getNote() != null && !currentAppt.getNote().trim().isEmpty()) {
            binding.blockOwnerNote.setVisibility(View.VISIBLE);
            binding.tvOwnerNote.setText("“" + currentAppt.getNote() + "”");
        } else {
            binding.blockOwnerNote.setVisibility(View.GONE);
        }

        binding.tvConfirmDialogBody.setText(currentAppt.getCustomer() + " sẽ được thông báo: "
                + currentAppt.getPet() + " đã được xác nhận lịch "
                + currentAppt.getService() + " (" + naturalDate + " · " + currentAppt.getTime() + ").");

        binding.tvNoticeConfirmedBody.setText(currentAppt.getCustomer() + " đã nhận thông báo xác nhận lịch lúc " + currentAppt.getTime() + ".");

        binding.tvFloatingToastMessage.setText("Đã xác nhận lịch hẹn cho " + currentAppt.getCustomer());
    }

    private void updateStatusBadge(String status) {
        binding.tvStatusBadge.setBackground(null);
        if ("CONFIRMED".equalsIgnoreCase(status)) {
            binding.tvStatusBadge.setText("● Đã xác nhận");
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.ds_success));
        } else if ("REJECTED".equalsIgnoreCase(status)) {
            binding.tvStatusBadge.setText("● Đã từ chối");
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.ds_error));
        } else if ("COMPLETED".equalsIgnoreCase(status)) {
            binding.tvStatusBadge.setText("● Đã hoàn thành");
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.ds_primary));
        } else if ("NO_SHOW".equalsIgnoreCase(status)) {
            binding.tvStatusBadge.setText("● Không đến");
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.ds_text_secondary));
        } else if ("CANCELLED".equalsIgnoreCase(status)) {
            binding.tvStatusBadge.setText("● Khách đã hủy");
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.ds_text_secondary));
        } else {
            binding.tvStatusBadge.setText("● Chờ xác nhận");
            binding.tvStatusBadge.setTextColor(ContextCompat.getColor(this, R.color.ds_warning));
        }
    }

    private void setupAppBar() {
        UiMotionUtils.attachSpringTouch(
                binding.btnBack,
                binding.btnMoreMenu,
                binding.btnCallCustomer,
                binding.btnConfirm,
                binding.btnReject,
                binding.btnComplete,
                binding.btnNoShow,
                binding.btnBackToList,
                binding.btnDialogConfirmAction,
                binding.btnSheetRejectAction,
                binding.chipReason1,
                binding.chipReason2,
                binding.chipReason3,
                binding.chipReason4
        );
        binding.btnBack.setOnClickListener(v -> finish());
        binding.btnMoreMenu.setOnClickListener(v -> {
            android.widget.PopupMenu menu = new android.widget.PopupMenu(this, v);
            menu.getMenu().add(0, 1, 0, "Tải lại thông tin lịch hẹn");
            menu.getMenu().add(0, 2, 1, "Sao chép mã lịch hẹn");
            menu.getMenu().add(0, 3, 2, "Gọi khách hàng");
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) {
                    Toast.makeText(this, "Đang làm mới dữ liệu lịch hẹn...", Toast.LENGTH_SHORT).show();
                    fetchLiveStaffAppointmentDetail();
                    return true;
                } else if (item.getItemId() == 2) {
                    String ref = currentAppt != null && currentAppt.getRef() != null ? currentAppt.getRef() : "";
                    android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null && !ref.isEmpty()) {
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("BookingRef", ref));
                        Toast.makeText(this, "Đã sao chép mã " + ref, Toast.LENGTH_SHORT).show();
                    }
                    return true;
                } else if (item.getItemId() == 3) {
                    String phone = currentAppt != null ? currentAppt.getCustomerPhone() : null;
                    if (phone != null && !phone.trim().isEmpty()) {
                        Intent callIntent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.replaceAll("\\s+", "")));
                        startActivity(callIntent);
                    } else {
                        Toast.makeText(this, "Chưa có số điện thoại khách hàng", Toast.LENGTH_SHORT).show();
                    }
                    return true;
                }
                return false;
            });
            menu.show();
        });
    }

    private void setupStateToggles() {
        if (binding.chipStatePending.getParent() instanceof View) {
            ((View) binding.chipStatePending.getParent()).setVisibility(View.GONE);
        }
    }

    private void applyState(String state) {
        currentState = state;

        updateStateChip(binding.chipStatePending, "default".equals(state));
        updateStateChip(binding.chipStateConfirmDialog, "confirm-dialog".equals(state));
        updateStateChip(binding.chipStateRejectDialog, "reject-dialog".equals(state));
        updateStateChip(binding.chipStateConfirmed, "success".equals(state));
        updateStateChip(binding.chipStateRejected, "rejected".equals(state));
        updateStateChip(binding.chipStateFailed, "failed".equals(state));

        binding.layoutConfirmDialogOverlay.setVisibility(View.GONE);
        binding.layoutRejectSheetOverlay.setVisibility(View.GONE);
        binding.layoutFloatingToast.setVisibility(View.GONE);

        binding.noticePending.setVisibility(View.GONE);
        binding.noticeConfirmed.setVisibility(View.GONE);
        binding.noticeRejected.setVisibility(View.GONE);
        binding.noticeFailed.setVisibility(View.GONE);

        if ("confirm-dialog".equals(state)) {
            binding.layoutConfirmDialogOverlay.setVisibility(View.VISIBLE);
            binding.layoutActionsPending.setVisibility(View.VISIBLE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.GONE);
            updateStatusBadge("PENDING");
            resetTimelineToPending();
        } else if ("reject-dialog".equals(state)) {
            binding.layoutRejectSheetOverlay.setVisibility(View.VISIBLE);
            binding.layoutActionsPending.setVisibility(View.VISIBLE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.GONE);
            updateStatusBadge("PENDING");
            resetTimelineToPending();
        } else if ("success".equals(state)) {
            binding.noticeConfirmed.setVisibility(View.VISIBLE);
            binding.layoutFloatingToast.setVisibility(View.VISIBLE);
            binding.layoutActionsPending.setVisibility(View.GONE);
            binding.layoutActionsConfirmed.setVisibility(View.VISIBLE);
            binding.btnBackToList.setVisibility(View.GONE);
            updateStatusBadge("CONFIRMED");

            binding.dotTimelineStep2.setBackgroundResource(R.drawable.bg_step_dot_active);
            binding.tvTimelineStep2Title.setText("Phòng khám đã xác nhận");
            binding.tvTimelineStep2Time.setText("Vừa xong");
            binding.dotTimelineStep3.setBackgroundResource(R.drawable.bg_step_dot_inactive);
            binding.tvTimelineStep3Title.setText("Ngày khám");
            binding.tvTimelineStep3Time.setText(currentAppt != null ? currentAppt.getTime() : "10:00");
        } else if ("rejected".equals(state)) {
            binding.noticeRejected.setVisibility(View.VISIBLE);
            binding.layoutActionsPending.setVisibility(View.GONE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.VISIBLE);
            updateStatusBadge("REJECTED");

            binding.dotTimelineStep2.setBackgroundResource(R.drawable.bg_step_dot_inactive);
            binding.tvTimelineStep2Title.setText("Chờ phòng khám xử lý");
            binding.tvTimelineStep2Time.setText("Đã xử lý");
            binding.dotTimelineStep3.setBackgroundResource(R.drawable.bg_danger_circle_soft);
            binding.tvTimelineStep3Title.setText("Phòng khám đã từ chối");
            binding.tvTimelineStep3Time.setText("Vừa xong");
        } else if ("completed".equals(state)) {
            binding.layoutActionsPending.setVisibility(View.GONE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.VISIBLE);
            updateStatusBadge("COMPLETED");

            binding.dotTimelineStep2.setBackgroundResource(R.drawable.bg_step_dot_active);
            binding.tvTimelineStep2Title.setText("Phòng khám đã xác nhận");
            binding.tvTimelineStep2Time.setText("Đã duyệt");
            binding.dotTimelineStep3.setBackgroundResource(R.drawable.bg_step_dot_active);
            binding.tvTimelineStep3Title.setText("Đã hoàn thành lượt khám");
            binding.tvTimelineStep3Time.setText("Hoàn tất");
        } else if ("no_show".equals(state)) {
            binding.layoutActionsPending.setVisibility(View.GONE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.VISIBLE);
            updateStatusBadge("NO_SHOW");

            binding.dotTimelineStep2.setBackgroundResource(R.drawable.bg_step_dot_active);
            binding.tvTimelineStep2Title.setText("Phòng khám đã xác nhận");
            binding.tvTimelineStep2Time.setText("Đã duyệt");
            binding.dotTimelineStep3.setBackgroundResource(R.drawable.bg_danger_circle_soft);
            binding.tvTimelineStep3Title.setText("Khách không đến hẹn");
            binding.tvTimelineStep3Time.setText("Đã ghi nhận");
        } else if ("cancelled".equals(state)) {
            binding.layoutActionsPending.setVisibility(View.GONE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.VISIBLE);
            updateStatusBadge("CANCELLED");

            binding.dotTimelineStep2.setBackgroundResource(R.drawable.bg_step_dot_inactive);
            binding.tvTimelineStep2Title.setText("Khách hàng đã hủy lịch");
            binding.tvTimelineStep2Time.setText("Đã hủy");
            binding.dotTimelineStep3.setBackgroundResource(R.drawable.bg_step_dot_inactive);
            binding.tvTimelineStep3Title.setText("Khung giờ đã mở lại");
            binding.tvTimelineStep3Time.setText("Đã cập nhật");
        } else if ("failed".equals(state)) {
            binding.noticeFailed.setVisibility(View.VISIBLE);
            binding.layoutActionsPending.setVisibility(View.VISIBLE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.GONE);
            updateStatusBadge("PENDING");
            resetTimelineToPending();
        } else {
            binding.noticePending.setVisibility(View.VISIBLE);
            binding.layoutActionsPending.setVisibility(View.VISIBLE);
            binding.layoutActionsConfirmed.setVisibility(View.GONE);
            binding.btnBackToList.setVisibility(View.GONE);
            updateStatusBadge("PENDING");
            resetTimelineToPending();
        }
    }

    private void resetTimelineToPending() {
        binding.dotTimelineStep2.setBackgroundResource(R.drawable.bg_step_dot_inactive);
        binding.tvTimelineStep2Title.setText("Chờ phòng khám xử lý");
        binding.tvTimelineStep2Time.setText("Đang chờ");
        binding.dotTimelineStep3.setBackgroundResource(R.drawable.bg_step_dot_inactive);
        binding.tvTimelineStep3Title.setText("Ngày khám");
        binding.tvTimelineStep3Time.setText(currentAppt != null ? currentAppt.getTime() : "10:00");
    }

    private void updateStateChip(TextView chip, boolean active) {
        if (active) {
            chip.setBackgroundResource(R.drawable.bg_chip_active);
            chip.setTextColor(ContextCompat.getColor(this, R.color.ds_primary));
        } else {
            chip.setBackgroundResource(R.drawable.bg_chip_inactive);
            chip.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
        }
    }

    private void setupStickyBarActions() {
        binding.btnConfirm.setOnClickListener(v -> applyState("confirm-dialog"));

        binding.btnReject.setOnClickListener(v -> applyState("reject-dialog"));

        binding.btnComplete.setOnClickListener(v -> {
            Long apptId = currentAppt != null ? currentAppt.getId() : null;
            if (apptId != null) {
                ApiClient.getAppointmentApi().completeAppointment(apptId).enqueue(new Callback<AppointmentResponse>() {
                    @Override
                    public void onResponse(Call<AppointmentResponse> call, Response<AppointmentResponse> response) {
                        if (isFinishing() || isDestroyed()) return;
                        if (response.isSuccessful()) {
                            if (currentAppt != null) currentAppt.setStatus("COMPLETED");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, "Đã hoàn thành lượt khám cho " + (currentAppt != null ? currentAppt.getPet() : "bé"), Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            String errMsg = ApiErrorParser.getMessage(response, "Không thể hoàn thành lịch hẹn");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, errMsg, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<AppointmentResponse> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(StaffAppointmentDetailsActivity.this, "Lỗi kết nối máy chủ khi hoàn thành lịch hẹn", Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                Toast.makeText(this, "Không tìm thấy thông tin lịch hẹn hợp lệ", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnNoShow.setOnClickListener(v -> {
            Long apptId = currentAppt != null ? currentAppt.getId() : null;
            if (apptId != null) {
                ApiClient.getAppointmentApi().noShowAppointment(apptId).enqueue(new Callback<AppointmentResponse>() {
                    @Override
                    public void onResponse(Call<AppointmentResponse> call, Response<AppointmentResponse> response) {
                        if (isFinishing() || isDestroyed()) return;
                        if (response.isSuccessful()) {
                            if (currentAppt != null) currentAppt.setStatus("NO_SHOW");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, "Đã ghi nhận khách không đến hẹn", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            String errMsg = ApiErrorParser.getMessage(response, "Không thể cập nhật trạng thái");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, errMsg, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<AppointmentResponse> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(StaffAppointmentDetailsActivity.this, "Lỗi kết nối máy chủ khi cập nhật lịch hẹn", Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                Toast.makeText(this, "Không tìm thấy thông tin lịch hẹn hợp lệ", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnBackToList.setOnClickListener(v -> finish());
    }

    private void setupDialogInteractions() {
        binding.btnDialogConfirmAction.setOnClickListener(v -> {
            Long apptId = currentAppt != null ? currentAppt.getId() : null;
            if (apptId != null) {
                ApiClient.getAppointmentApi().confirmAppointment(apptId).enqueue(new Callback<AppointmentResponse>() {
                    @Override
                    public void onResponse(Call<AppointmentResponse> call, Response<AppointmentResponse> response) {
                        if (isFinishing() || isDestroyed()) return;
                        if (response.isSuccessful()) {
                            if (currentAppt != null) currentAppt.setStatus("CONFIRMED");
                            applyState("success");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, "Đã xác nhận lịch hẹn thành công!", Toast.LENGTH_SHORT).show();
                        } else {
                            applyState("failed");
                            String errMsg = ApiErrorParser.getMessage(response, "Không thể xác nhận lịch hẹn");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, errMsg, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<AppointmentResponse> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) return;
                        applyState("failed");
                        Toast.makeText(StaffAppointmentDetailsActivity.this, "Lỗi kết nối máy chủ khi xác nhận lịch hẹn", Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                applyState("failed");
                Toast.makeText(this, "Không tìm thấy thông tin lịch hẹn hợp lệ", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnDialogConfirmDismiss.setOnClickListener(v -> {
            applyState("default");
        });

        binding.layoutConfirmDialogOverlay.setOnClickListener(v -> {
            applyState("default");
        });

        binding.chipReason1.setOnClickListener(v -> selectRejectReason(binding.chipReason1, "Hết chỗ"));
        binding.chipReason2.setOnClickListener(v -> selectRejectReason(binding.chipReason2, "Khung giờ không phù hợp"));
        binding.chipReason3.setOnClickListener(v -> selectRejectReason(binding.chipReason3, "Chưa có dịch vụ này"));
        binding.chipReason4.setOnClickListener(v -> selectRejectReason(binding.chipReason4, "Phòng khám nghỉ"));

        binding.btnSheetRejectAction.setOnClickListener(v -> {
            Long apptId = currentAppt != null ? currentAppt.getId() : null;
            if (apptId != null) {
                ApiClient.getAppointmentApi().rejectAppointment(apptId).enqueue(new Callback<AppointmentResponse>() {
                    @Override
                    public void onResponse(Call<AppointmentResponse> call, Response<AppointmentResponse> response) {
                        if (isFinishing() || isDestroyed()) return;
                        if (response.isSuccessful()) {
                            if (currentAppt != null) currentAppt.setStatus("REJECTED");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, "Đã từ chối với lý do: " + selectedRejectReason, Toast.LENGTH_SHORT).show();
                            applyState("rejected");
                        } else {
                            applyState("failed");
                            String errMsg = ApiErrorParser.getMessage(response, "Không thể từ chối lịch hẹn");
                            Toast.makeText(StaffAppointmentDetailsActivity.this, errMsg, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<AppointmentResponse> call, Throwable t) {
                        if (isFinishing() || isDestroyed()) return;
                        applyState("failed");
                        Toast.makeText(StaffAppointmentDetailsActivity.this, "Lỗi kết nối máy chủ khi từ chối lịch hẹn", Toast.LENGTH_SHORT).show();
                    }
                });
            } else {
                applyState("failed");
                Toast.makeText(this, "Không tìm thấy thông tin lịch hẹn hợp lệ", Toast.LENGTH_SHORT).show();
            }
        });

        binding.btnSheetRejectDismiss.setOnClickListener(v -> {
            applyState("default");
        });

        binding.layoutRejectSheetOverlay.setOnClickListener(v -> {
            applyState("default");
        });
    }

    private void selectRejectReason(TextView selectedChip, String reason) {
        selectedRejectReason = reason;
        UiMotionUtils.animateSelectionPop(selectedChip);

        TextView[] allChips = {binding.chipReason1, binding.chipReason2, binding.chipReason3, binding.chipReason4};
        for (TextView chip : allChips) {
            if (chip == selectedChip) {
                chip.setBackgroundResource(R.drawable.bg_chip_active);
                chip.setTextColor(ContextCompat.getColor(this, R.color.ds_primary));
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_inactive);
                chip.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            }
        }
    }
}
