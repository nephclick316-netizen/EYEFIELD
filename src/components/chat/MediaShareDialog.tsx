"use client";

import React from "react";
import { Image as ImageIcon, Video, FileText, MapPin } from "lucide-react";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Button } from "@/components/ui/button";

interface MediaShareDialogProps {
  isOpen: boolean;
  onOpenChange: (open: boolean) => void;
  onMediaSelect: (e: React.ChangeEvent<HTMLInputElement>) => void;
  onLocationShare?: () => void;
}

const MediaShareDialog: React.FC<MediaShareDialogProps> = ({
  isOpen,
  onOpenChange,
  onMediaSelect,
  onLocationShare
}) => {
  return (
    <Dialog open={isOpen} onOpenChange={onOpenChange}>
      <DialogContent className="sm:max-w-[425px] rounded-[2.5rem] p-6 bg-white dark:bg-secondary border-white/10 z-[100] shadow-2xl">
        <DialogHeader>
          <DialogTitle className="text-xl font-black text-accent">Share Media</DialogTitle>
        </DialogHeader>
        <div className="grid grid-cols-2 gap-4 py-4">
          <label className="h-24 rounded-2xl flex flex-col items-center justify-center gap-2 border border-white/10 bg-secondary/30 hover:bg-accent hover:text-white transition-all cursor-pointer group">
            <ImageIcon size={24} className="text-blue-500 group-hover:text-white" />
            <span className="text-xs font-bold">Images</span>
            <input type="file" className="hidden" multiple accept="image/*" onChange={onMediaSelect} />
          </label>
          <label className="h-24 rounded-2xl flex flex-col items-center justify-center gap-2 border border-white/10 bg-secondary/30 hover:bg-accent hover:text-white transition-all cursor-pointer group">
            <Video size={24} className="text-purple-500 group-hover:text-white" />
            <span className="text-xs font-bold">Videos</span>
            <input type="file" className="hidden" accept="video/*" onChange={onMediaSelect} />
          </label>
          <label className="h-24 rounded-2xl flex flex-col items-center justify-center gap-2 border border-white/10 bg-secondary/30 hover:bg-accent hover:text-white transition-all cursor-pointer group">
            <FileText size={24} className="text-orange-500 group-hover:text-white" />
            <span className="text-xs font-bold">Documents</span>
            <input type="file" className="hidden" accept=".pdf,.doc,.docx,.xls,.xlsx,.txt,.csv" onChange={onMediaSelect} />
          </label>
          <button 
            type="button"
            onClick={() => {
              onLocationShare?.();
              onOpenChange(false);
            }}
            className="h-24 rounded-2xl flex flex-col items-center justify-center gap-2 border border-white/10 bg-secondary/30 hover:bg-accent hover:text-white transition-all cursor-pointer group"
          >
            <MapPin size={24} className="text-red-500 group-hover:text-white" />
            <span className="text-xs font-bold">Location</span>
          </button>
        </div>
      </DialogContent>
    </Dialog>
  );
};

export default MediaShareDialog;