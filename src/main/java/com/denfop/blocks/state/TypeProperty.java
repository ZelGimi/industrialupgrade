package com.denfop.blocks.state;

import com.denfop.api.blockentity.MultiBlockEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TypeProperty extends Property<State> {


    public final String resourceLocationName;
    private final ConcurrentHashMap<MultiBlockEntity, StatesBlocks> mapStates;
    public final List<State> allowedValues;
    private final Map<State, Integer> valueIndices;
    List<StatesBlocks> locationBlocks;

    public TypeProperty(final Identifier identifier, final MultiBlockEntity teBlock) {
        super("type", State.class);
        this.resourceLocationName = identifier.toString();
        this.mapStates = new ConcurrentHashMap<>();
        this.locationBlocks = new LinkedList<>();

        String stateName = teBlock.hasActive() ? "active" : "";
        String[] multiModels = teBlock.getMultiModels(teBlock);
        final StatesBlocks state = new StatesBlocks(teBlock, stateName, multiModels);
        locationBlocks.add(state);
        mapStates.put(teBlock, state);
        List<State> values = new ArrayList<>(state.statesBlocks);
        if (values.size() == 1) {
            values.add(new State(teBlock, "invalid"));
        }
        this.allowedValues = List.copyOf(values);
        Map<State, Integer> indices = new HashMap<>();
        for (int index = 0; index < this.allowedValues.size(); index++) {
            indices.put(this.allowedValues.get(index), index);
        }
        this.valueIndices = Map.copyOf(indices);
        this.locationBlocks = new ArrayList<>(locationBlocks);
    }

    public List<StatesBlocks> getAllStates() {
        return this.locationBlocks;
    }

    public State getState(MultiBlockEntity teBlock) {
        return getState(teBlock, "");
    }


    public State getState(MultiBlockEntity teBlock, String active) {
        StatesBlocks state = mapStates.get(teBlock);
        return state == null ? null : state.getState(active);
    }

    public String getName() {
        return "type";
    }

    @Override
    public List<State> getPossibleValues() {
        return this.allowedValues;
    }

    @Override
    public int getInternalIndex(State state) {
        return this.valueIndices.getOrDefault(state, -1);
    }

    public Class<State> getValueClass() {
        return State.class;
    }


    public java.util.Optional<State> getValue(String value) {
        for (State block : allowedValues) {
            if (getName(block).equals(value)) {
                return java.util.Optional.of(block);
            }
        }
        return java.util.Optional.empty();
    }

    public String getName(State value) {
        return !value.state.isEmpty() ? value.teBlock.getName() + "_" + value.state : value.teBlock.getName();
    }


    public String toString() {
        return "TypeProperty{For " + this.resourceLocationName + '}';
    }

    public static class StatesBlocks {

        public final boolean hasActive;
        public List<State> statesBlocks = new ArrayList<>();


        public StatesBlocks(MultiBlockEntity block, String state, String[] multiModels) {
            statesBlocks.add(new State(block, ""));
            if (state.equals("active")) {
                statesBlocks.add(new State(block, state));
                this.hasActive = true;
            } else {
                this.hasActive = false;
            }
            if (multiModels != null) {
                for (final String multiModel : multiModels) {
                    statesBlocks.add(new State(block, multiModel));
                }
            }
        }


        public MultiBlockEntity getBlock() {
            return this.statesBlocks.get(0).teBlock;
        }

        public State getState(String stateName) {
            for (State state : this.statesBlocks) {
                if (state.state.equals(stateName)) {
                    return state;
                }
            }
            return this.statesBlocks.get(0);
        }

        public boolean hasActive() {
            return this.hasActive;
        }


        public boolean hasItem() {
            return this.getBlock().hasItem();
        }

        public String getName() {
            return this.getBlock().getName();
        }

    }

}
