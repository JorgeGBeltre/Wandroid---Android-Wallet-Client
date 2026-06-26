package com.wallet.wandroid.data.local;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import java.util.List;

@Dao
public interface CardDao {
    @Query("SELECT * FROM cards ORDER BY isDefault DESC")
    LiveData<List<CardEntity>> getCards();

    @Query("SELECT * FROM cards WHERE id = :id LIMIT 1")
    CardEntity getCardById(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<CardEntity> cards);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(CardEntity card);

    @Query("DELETE FROM cards WHERE id = :cardId")
    void deleteById(String cardId);

    @Query("UPDATE cards SET isDefault = (id = :cardId)")
    void setDefault(String cardId);

    @Query("DELETE FROM cards")
    void deleteAll();
}
