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

    public String requireKind(String kind) {
        if (!"INCOME".equals(kind) && !"EXPENSE".equals(kind)) {
            throw new IllegalArgumentException("Тип должен быть INCOME или EXPENSE");
        }
        return kind;
    }
}
