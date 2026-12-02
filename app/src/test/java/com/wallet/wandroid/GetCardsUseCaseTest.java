package com.wallet.wandroid;

import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import androidx.lifecycle.MutableLiveData;
import com.wallet.wandroid.core.Resource;
import com.wallet.wandroid.domain.model.Card;
import com.wallet.wandroid.domain.repository.CardRepository;
import com.wallet.wandroid.domain.usecase.GetCardsUseCase;
import java.util.ArrayList;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

public class GetCardsUseCaseTest {

    @Rule
    public InstantTaskExecutorRule instantExecutorRule = new InstantTaskExecutorRule();

    @Mock
    private CardRepository cardRepository;

    private GetCardsUseCase getCardsUseCase;

    @Before
    public void setUp() {
        MockitoAnnotations.openMocks(this);
        getCardsUseCase = new GetCardsUseCase(cardRepository);
    }

    @Test
    public void getCardsSuccess_returnsCardList() {
        List<Card> mockCards = new ArrayList<>();
        mockCards.add(new Card("c1", "John Doe", "1234", "**** **** **** 1234", "12", "28", "VISA", "DEBIT", true, "purple"));

        MutableLiveData<Resource<List<Card>>> liveData = new MutableLiveData<>();
        liveData.setValue(Resource.success(mockCards));

        when(cardRepository.getCards(false)).thenReturn(liveData);

        Resource<List<Card>> result = getCardsUseCase.execute(false).getValue();

        assertNotNull(result);
        assertEquals(Resource.Status.SUCCESS, result.status);
        assertEquals(1, result.data.size());
        assertEquals("1234", result.data.get(0).getLast4Digits());
        verify(cardRepository).getCards(false);
    }
}
