package com.inventaris.controller;

import com.inventaris.Main;
import com.inventaris.dao.UserDAO;
import com.inventaris.model.User;
import com.inventaris.util.AlertUtil;
import com.inventaris.util.LogActivityUtil;
import com.inventaris.util.SessionManager;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * UserController - Admin Management Panel (Clean Version)
 * Manage ONLY users here.
 */
public class UserController implements Initializable {
    
    // ============================================================
    // TAB 1: KELOLA USER
    // ============================================================
    @FXML private TableView<User> userTable;
    @FXML private TableColumn<User, Integer> colUserId;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colNama;
    @FXML private TableColumn<User, String> colRole;
    @FXML private TableColumn<User, String> colStatus;
    @FXML private TableColumn<User, Void> colUserAction;
    
    @FXML private TextField searchUserField; // Search bar yang kamu minta
    
    // DAOs
    private final UserDAO userDAO = new UserDAO();
    private final SessionManager sessionManager = SessionManager.getInstance();
    
    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // Check admin access
        if (!sessionManager.isAdmin()) {
            AlertUtil.showError("Access Denied", "Hanya admin yang dapat mengakses halaman ini!");
            return;
        }
        
        // Setup tables (HANYA USER)
        setupUserTable();
        
        // Load data (HANYA USER)
        loadAllUsers();
        
        System.out.println("✅ User Management initialized");
    }
    
    // ============================================================
    // LOGIKA TABEL USER
    // ============================================================
    
    private void setupUserTable() {
        colUserId.setCellValueFactory(new PropertyValueFactory<>("idUser"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colNama.setCellValueFactory(new PropertyValueFactory<>("nama"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        
        // Warna Status
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) {
                    setText(null); setStyle("");
                } else {
                    setText(status);
                    if ("aktif".equals(status)) {
                        setStyle("-fx-background-color: #d4edda; -fx-text-fill: #155724; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-background-color: #f8d7da; -fx-text-fill: #721c24; -fx-font-weight: bold;");
                    }
                }
            }
        });
        
        // Tombol Aksi
        colUserAction.setCellFactory(col -> new TableCell<>() {
            private final Button btnToggle = new Button();
            private final Button btnReset = new Button("🔑 Reset");
            private final HBox buttons = new HBox(5, btnToggle, btnReset);
            
            {
                btnToggle.getStyleClass().add("btn-warning");
                btnReset.getStyleClass().add("btn-secondary");
                
                btnToggle.setOnAction(e -> {
                    User user = getTableView().getItems().get(getIndex());
                    toggleUserStatus(user);
                });
                
                btnReset.setOnAction(e -> {
                    User user = getTableView().getItems().get(getIndex());
                    resetPassword(user);
                });
            }
            
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    User user = getTableView().getItems().get(getIndex());
                    btnToggle.setText("aktif".equals(user.getStatus()) ? "❌ Nonaktif" : "✅ Aktifkan");
                    
                    // Styling dinamis tombol
                    if ("aktif".equals(user.getStatus())) {
                        btnToggle.setStyle("-fx-background-color: #ffc107; -fx-text-fill: black;");
                    } else {
                        btnToggle.setStyle("-fx-background-color: #28a745; -fx-text-fill: white;");
                    }
                    
                    setGraphic(buttons);
                }
            }
        });
    }
    
    private void loadAllUsers() {
        try {
            List<User> users = userDAO.getAllUsers();
            
            // --- FITUR SEARCH (Permintaan Kamu) ---
            String keyword = "";
            if (searchUserField != null) {
                keyword = searchUserField.getText().toLowerCase().trim();
            }
            
            // Filter list jika ada keyword search
            if (!keyword.isEmpty()) {
                String finalKeyword = keyword;
                users.removeIf(u -> 
                    !u.getUsername().toLowerCase().contains(finalKeyword) && 
                    !u.getNama().toLowerCase().contains(finalKeyword)
                );
            }
            // -------------------------------------
            
            ObservableList<User> observableList = FXCollections.observableArrayList(users);
            userTable.setItems(observableList);
            
        } catch (Exception e) {
            AlertUtil.showError("Error", "Gagal memuat data user!");
            e.printStackTrace();
        }
    }
    
    // --- AKSI USER ---
    
    private void toggleUserStatus(User user) {
        String newStatus = "aktif".equals(user.getStatus()) ? "nonaktif" : "aktif";
        String action = "aktif".equals(newStatus) ? "mengaktifkan" : "menonaktifkan";
        
        if (!AlertUtil.showConfirmation("Konfirmasi", "Yakin " + action + " user " + user.getUsername() + "?")) {
            return;
        }
        
        user.setStatus(newStatus);
        if (userDAO.updateUser(user)) {
            AlertUtil.showSuccess("Berhasil", "Status user berhasil diubah!");
            LogActivityUtil.log(sessionManager.getCurrentUsername(), action + " user: " + user.getUsername(), "UPDATE_USER_STATUS", sessionManager.getCurrentRole());
            loadAllUsers();
        } else {
            AlertUtil.showError("Gagal", "Gagal mengubah status user!");
        }
    }
    
    private void resetPassword(User user) {
        String newPassword = AlertUtil.showInputDialog("Reset Password", "Reset password untuk: " + user.getUsername(), "Masukkan password baru:");
        if (newPassword == null || newPassword.trim().isEmpty()) return;
        
        if (userDAO.changePassword(user.getIdUser(), newPassword)) {
            AlertUtil.showSuccess("Berhasil", "Password berhasil direset!");
            LogActivityUtil.log(sessionManager.getCurrentUsername(), "Reset password user: " + user.getUsername(), "RESET_PASSWORD", sessionManager.getCurrentRole());
        } else {
            AlertUtil.showError("Gagal", "Gagal reset password!");
        }
    }
    
    // --- FITUR SEARCH HANDLER ---
    
    @FXML
    private void handleSearchUser() {
        // Cukup panggil loadAllUsers, karena logika filternya sudah saya masukkan di sana
        loadAllUsers();
    }
    
    // ============================================================
    // NAVIGASI
    // ============================================================
    
    

}