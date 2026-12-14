package com.darkkyoung.bountyhunter.core;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class LuckyDrawTest {
    private static Catalog catalog() {
        return new Catalog(List.of(
                new Catalog.Entry("minecraft:dirt","F",1,10,1),
                new Catalog.Entry("minecraft:sand","F",1,10,1),
                new Catalog.Entry("minecraft:coal","E",1,50,1),
                new Catalog.Entry("minecraft:iron_ingot","D",1,200,1),
                new Catalog.Entry("minecraft:gold_ingot","C",1,800,1),
                new Catalog.Entry("minecraft:diamond","B",1,3500,1),
                new Catalog.Entry("minecraft:elytra","A",1,15000,1)));
    }
    @Test void oddsAndWinningCell() {
        var random=new Random(41);
        var counts=new java.util.HashMap<String,Integer>();
        for(int i=0;i<20_000;i++){
            var roll=LuckyDraw.draw(catalog(),random);
            assertEquals(LuckyDraw.STRIP_SIZE,roll.strip().size());
            assertEquals(roll.prize().itemId(),roll.strip().get(LuckyDraw.WIN_INDEX));
            assertEquals(roll.prize().tier().equals("X"),roll.prize().itemId().equals("minecraft:dirt"));
            counts.merge(roll.prize().tier(),1,Integer::sum);
        }
        assertTrue(Math.abs(counts.get("X")/20000.0-0.25)<0.02);
        assertTrue(Math.abs(counts.get("F")/20000.0-0.30)<0.02);
        assertTrue(counts.get("A")>10 && counts.get("A")<80);
    }
    @Test void chargeTenWithoutReplacingBounties() {
        var catalog=catalog();
        var id=UUID.randomUUID();var player=UUID.randomUUID();
        var board=new Board(catalog.entries().subList(0,3).stream().map(e->new Board.Slot(e,1)).toList(),10);
        var session=new SessionBoards(catalog,new Random(1),new MatchState(id,MatchState.Stage.RUNNING,
                java.util.Map.of(player,new MatchState.Participant("Lucky",board))));
        assertEquals(SessionBoards.Purchase.OK,session.buyLucky(player,id));
        assertEquals(java.math.BigInteger.ZERO,session.snapshot().balance(player));
        assertEquals(board,session.current(player));
        assertEquals(SessionBoards.Purchase.INSUFFICIENT,session.buyLucky(player,id));
        assertEquals(SessionBoards.Purchase.INACTIVE,session.buyLucky(player,UUID.randomUUID()));
    }
}
