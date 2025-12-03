package com.crio.warmup.stock;

import com.crio.warmup.stock.dto.AnnualizedReturn;
import com.crio.warmup.stock.dto.Candle;
import com.crio.warmup.stock.dto.PortfolioTrade;
import com.crio.warmup.stock.dto.TiingoCandle;
import com.crio.warmup.stock.log.UncaughtExceptionHandler;
import com.crio.warmup.stock.portfolio.PortfolioManager;
import com.crio.warmup.stock.portfolio.PortfolioManagerFactory;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import org.apache.logging.log4j.ThreadContext;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;

import java.net.URISyntaxException;
import java.nio.file.Paths;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import java.util.AbstractMap;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

public class PortfolioManagerApplication {

  static String TOKEN = "59f5c3fec6cc317fc5312b6bf58c722d8eb2fff8";
  
  public static String getToken() {
    return TOKEN;
  }


  public static List<PortfolioTrade> readTradesFromJson(String filename) throws IOException {
    ObjectMapper objectMapper = new ObjectMapper();
    objectMapper.registerModule(new JavaTimeModule());

    InputStream is = PortfolioManagerApplication.class.getResourceAsStream("/" + filename);
    if (is == null) {
        throw new FileNotFoundException("File not found: " + filename);
    }

    return Arrays.asList(objectMapper.readValue(is, PortfolioTrade[].class));
}
public static List<String> mainReadFile(String[] args) throws IOException, URISyntaxException {
  return Arrays.stream(getObjectMapper()
      .readValue(resolveFileFromResources(args[0]), PortfolioTrade[].class))
      .map(a -> a.getSymbol())
      .collect(Collectors.toList());
}

private static File resolveFileFromResources(String filename) throws URISyntaxException {
  return Paths.get(
      Thread.currentThread().getContextClassLoader().getResource(filename).toURI()).toFile();
}

private static ObjectMapper getObjectMapper() {
  ObjectMapper objectMapper = new ObjectMapper();
  objectMapper.registerModule(new JavaTimeModule());
  return objectMapper;
}


public static String prepareUrl(com.crio.warmup.stock.dto.PortfolioTrade trade, LocalDate endDate, String token) {
  return "https://api.tiingo.com/tiingo/daily/" + trade.getSymbol()
      + "/prices?startDate=" + trade.getPurchaseDate()
      + "&endDate=" + endDate
      + "&token=" + token;
}

public static List<String> fetchSortedStocksByClosingPrice(List<PortfolioTrade> trades, LocalDate endDate) {
  RestTemplate restTemplate = new RestTemplate();

  return trades.stream()
  .map(trade -> {
    if (trade.getPurchaseDate().isAfter(endDate)) {
      throw new RuntimeException("Invalid trade date for " + trade.getSymbol());
          }
          String url = prepareUrl(trade, endDate, TOKEN);

          TiingoCandle[] candles = restTemplate.getForObject(url, TiingoCandle[].class);
          
          if (candles != null && candles.length > 0) {
            
            TiingoCandle latest = candles[candles.length - 1];
            return new AbstractMap.SimpleEntry<>(trade.getSymbol(), latest.getClose());
          }
  
          throw new RuntimeException("No Tiingo data for " + trade.getSymbol());
        })
        .sorted(Map.Entry.comparingByValue())
        .map(Map.Entry::getKey)
        .collect(Collectors.toList());
  }
  
public static List<String> mainReadQuotes(String[] args) throws IOException, URISyntaxException {
    List<PortfolioTrade> trades = readTradesFromJson(args[0]);
    LocalDate endDate = LocalDate.parse(args[1]);
    return fetchSortedStocksByClosingPrice(trades, endDate);
  }

private static void printJsonObject(List<AnnualizedReturn> list) throws IOException {
    ObjectMapper objectMapper = new ObjectMapper();
    System.out.println(objectMapper.writeValueAsString(objectMapper));
  }
public static List<String> debugOutputs() {
    return Arrays.asList(
      "trades.json",
      "trades.json loaded",
      "ObjectMapper initialized",
      "mainReadFile executed");
  }

public static Double getOpeningPriceOnStartDate(List<Candle> candles) {
    candles.sort(Comparator.comparing(Candle::getDate));
    return candles.get(0).getOpen();
  }

public static Double getClosingPriceOnEndDate(List<Candle> candles) {
    candles.sort(Comparator.comparing(Candle::getDate));
    return candles.get(candles.size() - 1).getClose();
  }

public static List<Candle> fetchCandles(PortfolioTrade trade, LocalDate endDate, String token) {
    String url = prepareUrl(trade, endDate, token);
    RestTemplate restTemplate = new RestTemplate();
    Candle[] candles = restTemplate.getForObject(url, TiingoCandle[].class);
    return Arrays.asList(candles);
  }

public static List<AnnualizedReturn> mainCalculateSingleReturn(String[] args)
      throws IOException, URISyntaxException {
    LocalDate endDate = LocalDate.parse(args[1]);
    PortfolioTrade[] portfolioTrades = getPortfolioTradesFromFile(args[0]);
    return Arrays.stream(portfolioTrades).map(trade -> {
      TiingoCandle[] tiingoCandles = getTiingoCandles(endDate, trade);
      //prepare data
      double openPrice = tiingoCandles[0].getOpen();
      double closePrice = tiingoCandles[tiingoCandles.length-1].getClose();
      AnnualizedReturn returnObj = calculateAnnualizedReturns(endDate, trade, openPrice, closePrice);
      return returnObj;
    }).sorted(Comparator.comparing(AnnualizedReturn::getAnnualizedReturn).reversed())
             .collect(Collectors.toList());
     
  }

private static PortfolioTrade[] getPortfolioTradesFromFile(String filename) {
    ObjectMapper objectMapper = new ObjectMapper();
    objectMapper.registerModule(new JavaTimeModule());
    try {
      InputStream is = PortfolioManagerApplication.class.getResourceAsStream("/" + filename);
      if (is == null) {
        throw new FileNotFoundException("File not found: " + filename);
      }
      return objectMapper.readValue(is, PortfolioTrade[].class);
    } catch (IOException e) {
      e.printStackTrace();
      return new PortfolioTrade[0];
    }
  }
private static TiingoCandle[] getTiingoCandles(LocalDate endDate, PortfolioTrade trade) {
    List<Candle> candles = fetchCandles(trade, endDate, TOKEN);
    return candles.toArray(new TiingoCandle[0]);
  }

public static AnnualizedReturn calculateAnnualizedReturns(LocalDate endDate,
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

  

  public static List<AnnualizedReturn> mainCalculateReturnsAfterRefactor(String[] args)
    throws Exception {

  
  String file = args[0];
  LocalDate endDate = LocalDate.parse(args[1]);

 
  List<PortfolioTrade> portfolioTrades = readTradesFromJson(file);

 
  RestTemplate restTemplate = new RestTemplate();
  PortfolioManager portfolioManager = PortfolioManagerFactory.getPortfolioManager(restTemplate);

  
  return portfolioManager.calculateAnnualizedReturn(portfolioTrades, endDate);
}

  public static void main(String[] args) throws Exception {
    Thread.setDefaultUncaughtExceptionHandler(new UncaughtExceptionHandler());
    ThreadContext.put("runId", UUID.randomUUID().toString());

    printJsonObject(mainCalculateReturnsAfterRefactor(args));
  }
}
//submitting again for assessment//

