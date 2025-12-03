
package com.crio.warmup.stock.portfolio;

import static java.time.temporal.ChronoUnit.DAYS;
import static java.time.temporal.ChronoUnit.SECONDS;
import com.crio.warmup.stock.PortfolioManagerApplication;
import com.crio.warmup.stock.dto.AnnualizedReturn;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.PortfolioTrade;
import com.crio.warmup.stock.dto.TiingoCandle;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.springframework.web.client.RestTemplate;

public class PortfolioManagerImpl implements PortfolioManager {




  // Caution: Do not delete or modify the constructor, or else your build will break!
  // This is absolutely necessary for backward compatibility
  private RestTemplate restTemplate;
  protected PortfolioManagerImpl(RestTemplate restTemplate) {
    this.restTemplate = restTemplate;
  }


  //TODO: CRIO_TASK_MODULE_REFACTOR
  // 1. Now we want to convert our code into a module, so we will not call it from main anymore.
  //    Copy your code from Module#3 PortfolioManagerApplication#calculateAnnualizedReturn
  //    into #calculateAnnualizedReturn function here and ensure it follows the method signature.
  // 2. Logic to read Json file and convert them into Objects will not be required further as our
  //    clients will take care of it, going forward.

  // Note:
  // Make sure to exercise the tests inside PortfolioManagerTest using command below:
  // ./gradlew test --tests PortfolioManagerTest

  //CHECKSTYLE:OFF

  @Override
public List<AnnualizedReturn> calculateAnnualizedReturn(List<PortfolioTrade> portfolioTrades, LocalDate endDate) {
  List<AnnualizedReturn> annualizedReturns = new ArrayList<>();

  for (PortfolioTrade trade : portfolioTrades) {
    try {
      List<Candle> candles = getStockQuote(trade.getSymbol(), trade.getPurchaseDate(), endDate);
      Double buyPrice = getOpeningPriceOnStartDate(candles);
      Double sellPrice = getClosingPriceOnEndDate(candles);

      AnnualizedReturn annualizedReturn = calculateAnnualizedReturns(endDate, trade, buyPrice, sellPrice);
      annualizedReturns.add(annualizedReturn);
    } catch (JsonProcessingException e) {
      e.printStackTrace();  // or log it if needed
    }
  }

  // Sort the returns in descending order
  annualizedReturns.sort(getComparator());
  return annualizedReturns;
}

  private Comparator<AnnualizedReturn> getComparator() {
    return Comparator.comparing(AnnualizedReturn::getAnnualizedReturn).reversed();
  }

  //CHECKSTYLE:OFF

  // TODO: CRIO_TASK_MODULE_REFACTOR
  //  Extract the logic to call Tiingo third-party APIs to a separate function.
  //  Remember to fill out the buildUri function and use that.


  public List<Candle> getStockQuote(String symbol, LocalDate from, LocalDate to)
      throws JsonProcessingException {
        String url = buildUri(symbol, from, to);

        TiingoCandle[] response = restTemplate.getForObject(url, TiingoCandle[].class);
        return Arrays.asList(response);
}
     
  protected String buildUri(String symbol, LocalDate startDate, LocalDate endDate) {
    String token = PortfolioManagerApplication.getToken();
    return String.format("https://api.tiingo.com/tiingo/daily/%s/prices?startDate=%s&endDate=%s&token=%s",
            symbol, startDate.toString(), endDate.toString(), token);
  }
  public AnnualizedReturn calculateAnnualizedReturns(LocalDate endDate,
  PortfolioTrade trade, Double buyPrice, Double sellPrice) {
    double totalReturn = (sellPrice - buyPrice) / buyPrice;
    System.out.println("buy-price = "+ buyPrice);
    System.out.println("sell-price = "+ sellPrice);
    System.out.println("total-return = "+ totalReturn);
    
    double numYears = ChronoUnit.DAYS.between(trade.getPurchaseDate(), endDate) / 365.24;
    System.out.println("num years = "+ numYears);
    
    double annualizedReturns = Math.pow((1 + totalReturn), (1 / numYears)) - 1;
    System.out.println("annualized return = "+ annualizedReturns);
    
    return new AnnualizedReturn(trade.getSymbol(), annualizedReturns, totalReturn);
}

  public static Double getOpeningPriceOnStartDate(List<Candle> candles) {
  candles.sort(Comparator.comparing(Candle::getDate));
  return candles.get(0).getOpen();
}

  public static Double getClosingPriceOnEndDate(List<Candle> candles) {
  candles.sort(Comparator.comparing(Candle::getDate));
  return candles.get(candles.size() - 1).getClose();
}

  }

