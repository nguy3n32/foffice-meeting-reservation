package vn.foffice.backend.users.dto;

public record EntityPermission(boolean view, boolean create, boolean edit, boolean delete) {
}
