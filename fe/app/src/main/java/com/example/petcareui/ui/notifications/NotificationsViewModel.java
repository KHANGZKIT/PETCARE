package com.example.petcareui.ui.notifications;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.petcareui.data.dto.response.AppointmentResponse;
import com.example.petcareui.data.repository.AppointmentRepository;
import com.example.petcareui.data.repository.RepositoryCallback;

import java.util.Collections;
import java.util.List;

public class NotificationsViewModel extends ViewModel {

    private final AppointmentRepository appointmentRepository = new AppointmentRepository();

    private final MutableLiveData<List<AppointmentResponse>> appointmentSnapshots = new MutableLiveData<>();
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();

    public LiveData<List<AppointmentResponse>> getAppointmentSnapshots() {
        return appointmentSnapshots;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public void loadNotifications(boolean isStaff) {
        errorMessage.setValue(null);
        RepositoryCallback<List<AppointmentResponse>> callback = new RepositoryCallback<List<AppointmentResponse>>() {
            @Override
            public void onSuccess(List<AppointmentResponse> data) {
                errorMessage.setValue(null);
                appointmentSnapshots.setValue(data != null ? data : Collections.emptyList());
            }

            @Override
            public void onError(int httpCode, String message) {
                String msg = (message != null && !message.trim().isEmpty())
                        ? message
                        : "Không thể tải thông báo. Vui lòng kiểm tra kết nối và thử lại.";
                errorMessage.setValue(msg);
                appointmentSnapshots.setValue(Collections.emptyList());
            }
        };

        if (isStaff) {
            appointmentRepository.getClinicAppointments(null, callback);
        } else {
            appointmentRepository.getMyAppointments(callback);
        }
    }
}
