package service;

import model.Category;
import repository.CategoryRepository;

import java.sql.SQLException;
import java.util.List;

public final class CategoryService {
    private final CategoryRepository repository = new CategoryRepository();

    public long addCategory(long userId, String name, String kind) throws SQLException {
        if (name == null || name.isBlank() || name.trim().length() > 100) {
            throw new IllegalArgumentException("Укажите название категории длиной до 100 символов");
        }
        return repository.insert(userId, name.trim(), requireKind(kind));
    }

    public List<Category> getCategories(long userId) throws SQLException {
        return repository.findAll(userId);
    }

    public void updateCategory(long userId, long categoryId, String name, String kind) throws SQLException {
        if (name == null || name.isBlank() || name.trim().length() > 100) {
            throw new IllegalArgumentException("Укажите название категории длиной до 100 символов");
        }
        if (!repository.update(userId, categoryId, name.trim(), requireKind(kind))) {
            throw new IllegalArgumentException("Категория не найдена или её тип нельзя изменить: есть операции либо история бюджетов");
        }
    }

    public void deleteCategory(long userId, long categoryId) throws SQLException {
        try {
            if (!repository.deleteUnused(userId, categoryId)) {
                throw new IllegalArgumentException("Категория не найдена или используется в операциях либо бюджетах. История сохранена");
            }
        } catch (SQLException exception) {
            if (exception.getErrorCode() == 1451) {
                throw new IllegalArgumentException("Категория используется в операциях и не может быть удалена");
            }
            throw exception;
        }
    }

    public String requireKind(String kind) {
        if (!"INCOME".equals(kind) && !"EXPENSE".equals(kind)) {
            throw new IllegalArgumentException("Тип должен быть INCOME или EXPENSE");
        }
        return kind;
    }
}
